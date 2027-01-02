use image::AnimationDecoder;
use image::codecs::gif::GifDecoder;
use jni::JNIEnv;
use jni::objects::{JByteArray, JClass};
use jni::sys::{jbyteArray, jint};
use std::io::{Cursor, Write};
use std::num::NonZeroU64;
use zopfli::{Format, Options};

/// JNI entry point:
/// com.mgneg.tgsstudio.engine.TgradishNativeBridge.nativeZopfliCompress(byte[] rawJson) -> byte[]
///
/// Uses Zopfli ultra-compact GZIP compression to shrink Lottie JSON 5-18% smaller
/// than standard Deflater, helping complex stickers fit Telegram's strict 64 KB limit.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeZopfliCompress(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jbyteArray {
    let raw = match env.convert_byte_array(input) {
        Ok(bytes) => bytes,
        Err(_) => return std::ptr::null_mut(),
    };

    let gz = compress_zopfli_or_gzip(&raw, 10);
    if gz.is_empty() {
        return std::ptr::null_mut();
    }

    match env.byte_array_from_slice(&gz) {
        Ok(arr) => arr.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

/// JNI entry point:
/// com.mgneg.tgsstudio.engine.TgradishNativeBridge.nativeConvertPixelArtToTgs(byte[] mediaBytes) -> byte[]
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeConvertPixelArtToTgs(
    env: JNIEnv,
    class: JClass,
    input: JByteArray,
) -> jbyteArray {
    Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeConvertMediaToTgsWithGrid(
        env, class, input, 28,
    )
}

/// JNI entry point:
/// com.mgneg.tgsstudio.engine.TgradishNativeBridge.nativeConvertMediaToTgsWithGrid(byte[] mediaBytes, int gridSize) -> byte[]
///
/// Supports both animated multi-frame GIFs and static PNG / WebP / JPEG images,
/// converting them into 512x512 60fps Telegram-compliant .tgs vector animations.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeConvertMediaToTgsWithGrid(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
    grid_size: jint,
) -> jbyteArray {
    let raw = match env.convert_byte_array(input) {
        Ok(bytes) => bytes,
        Err(_) => return std::ptr::null_mut(),
    };

    let dim = (grid_size.clamp(16, 40)) as u32;

    // Check if input is a multi-frame GIF first
    if raw.len() >= 6 && (&raw[0..6] == b"GIF89a" || &raw[0..6] == b"GIF87a") {
        if let Ok(decoder) = GifDecoder::new(Cursor::new(&raw)) {
            if let Ok(frames) = decoder.into_frames().collect_frames() {
                if frames.len() > 1 {
                    let max_sampled = 10usize;
                    let step = ((frames.len() as f64) / (max_sampled as f64)).ceil().max(1.0) as usize;
                    let sampled: Vec<_> = frames.into_iter().step_by(step).take(max_sampled).collect();
                    let count = sampled.len();
                    let total_frames = 120usize;
                    let slice = (total_frames / count).max(6);
                    let gif_dim = dim.min(24);

                    let mut layers = Vec::with_capacity(count);
                    for (idx, frame) in sampled.into_iter().enumerate() {
                        let dyn_img = image::DynamicImage::ImageRgba8(frame.into_buffer());
                        let rgba = dyn_img
                            .resize_exact(gif_dim, gif_dim, image::imageops::FilterType::Nearest)
                            .to_rgba8();
                        let shapes = vectorize_rgba_to_rle_groups(&rgba, gif_dim);
                        let ip = idx * slice;
                        let op = if idx + 1 == count { total_frames } else { (idx + 1) * slice };
                        layers.push(format!(
                            r#"{{"ddd":0,"ind":{},"ty":4,"nm":"Frame_{}","sr":1,"ks":{{"o":{{"a":0,"k":100}},"r":{{"a":0,"k":0}},"p":{{"a":0,"k":[256,256,0]}},"a":{{"a":0,"k":[0,0,0]}},"s":{{"a":0,"k":[100,100,100]}}}},"ao":0,"shapes":[{}],"ip":{},"op":{},"st":0,"bm":0}}"#,
                            idx + 1,
                            idx + 1,
                            shapes.join(","),
                            ip,
                            op
                        ));
                    }

                    let lottie_json = format!(
                        r#"{{"tgs":1,"v":"5.5.2","fr":60,"ip":0,"op":{},"w":512,"h":512,"nm":"tgradish_gif","ddd":0,"assets":[],"layers":[{}]}}"#,
                        total_frames,
                        layers.join(",")
                    );
                    let gz = compress_zopfli_or_gzip(lottie_json.as_bytes(), 6);
                    return match env.byte_array_from_slice(&gz) {
                        Ok(arr) => arr.into_raw(),
                        Err(_) => std::ptr::null_mut(),
                    };
                }
            }
        }
    }

    let img = match image::load_from_memory(&raw) {
        Ok(i) => i
            .resize_exact(dim, dim, image::imageops::FilterType::Nearest)
            .to_rgba8(),
        Err(_) => return std::ptr::null_mut(),
    };

    let groups = vectorize_rgba_to_rle_groups(&img, dim);
    let lottie_json = format!(
        r#"{{"tgs":1,"v":"5.5.2","fr":60,"ip":0,"op":120,"w":512,"h":512,"nm":"tgradish_pixel","ddd":0,"assets":[],"layers":[{{"ddd":0,"ind":1,"ty":4,"nm":"PixelArt","sr":1,"ks":{{"o":{{"a":0,"k":100}},"r":{{"a":0,"k":0}},"p":{{"a":0,"k":[256,256,0]}},"a":{{"a":0,"k":[0,0,0]}},"s":{{"a":1,"k":[{{"t":0,"s":[100,100,100],"o":{{"x":[0.35,0.35,0.35],"y":[0,0,0]}},"i":{{"x":[0.65,0.65,0.65],"y":[1,1,1]}}}},{{"t":60,"s":[106,106,100],"o":{{"x":[0.35,0.35,0.35],"y":[0,0,0]}},"i":{{"x":[0.65,0.65,0.65],"y":[1,1,1]}}}},{{"t":120,"s":[100,100,100]}}]}}}},"ao":0,"shapes":[{}],"ip":0,"op":120,"st":0,"bm":0}}]}}"#,
        groups.join(",")
    );

    let gz = compress_zopfli_or_gzip(lottie_json.as_bytes(), 6);
    match env.byte_array_from_slice(&gz) {
        Ok(arr) => arr.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn vectorize_rgba_to_rle_groups(img: &image::RgbaImage, dim: u32) -> Vec<String> {
    let cell = 512.0 / (dim as f64);
    let mut groups = Vec::new();
    for y in 0..dim {
        let mut x = 0u32;
        while x < dim {
            let px = img.get_pixel(x, y);
            if px[3] < 40 {
                x += 1;
                continue;
            }
            let qr = (px[0] / 24) * 24;
            let qg = (px[1] / 24) * 24;
            let qb = (px[2] / 24) * 24;
            let start_x = x;
            while x < dim {
                let n = img.get_pixel(x, y);
                if n[3] < 40
                    || (n[0] / 24) * 24 != qr
                    || (n[1] / 24) * 24 != qg
                    || (n[2] / 24) * 24 != qb
                {
                    break;
                }
                x += 1;
            }
            let run_w = (x - start_x) as f64 * cell;
            let cx = (start_x as f64 * cell) + (run_w / 2.0) - 256.0;
            let cy = (y as f64 * cell) + (cell / 2.0) - 256.0;
            let r = ((qr as f64 / 255.0) * 100.0).round() / 100.0;
            let g = ((qg as f64 / 255.0) * 100.0).round() / 100.0;
            let b = ((qb as f64 / 255.0) * 100.0).round() / 100.0;

            groups.push(format!(
                r#"{{"ty":"gr","nm":"p","it":[{{"ty":"rc","d":1,"s":{{"a":0,"k":[{:.1},{:.1}]}},"p":{{"a":0,"k":[{:.1},{:.1}]}},"r":{{"a":0,"k":0}}}},{{"ty":"fl","c":{{"a":0,"k":[{},{},{},1]}},"o":{{"a":0,"k":100}},"r":1}},{{"ty":"tr","p":{{"a":0,"k":[0,0]}},"a":{{"a":0,"k":[0,0]}},"s":{{"a":0,"k":[100,100]}},"r":{{"a":0,"k":0}},"o":{{"a":0,"k":100}}}}]}}"#,
                run_w + 0.5,
                cell + 0.5,
                cx,
                cy,
                r,
                g,
                b
            ));
        }
    }
    groups
}

fn compress_zopfli_or_gzip(data: &[u8], iterations: u64) -> Vec<u8> {
    let mut gz = Vec::new();
    let opts = Options {
        iteration_count: NonZeroU64::new(iterations.max(1)).unwrap(),
        ..Options::default()
    };
    if zopfli::compress(opts, Format::Gzip, data, &mut gz).is_err() {
        let mut enc = flate2::write::GzEncoder::new(Vec::new(), flate2::Compression::best());
        let _ = enc.write_all(data);
        gz = enc.finish().unwrap_or_default();
    }
    gz
}
