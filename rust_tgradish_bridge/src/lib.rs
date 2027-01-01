use jni::objects::{JByteArray, JClass};
use jni::sys::jbyteArray;
use jni::JNIEnv;
use std::io::Write;
use zopfli::{Format, Options};

/// JNI entry point:
/// com.mgneg.tgsstudio.engine.TgradishNativeBridge.nativeZopfliCompress(byte[] rawJson) -> byte[]
///
/// Uses Zopfli (same ultra-compact compressor used by sliva0/tgradish) to shrink
/// Lottie JSON 5-15% smaller than standard Java GZIPOutputStream, helping complex
/// stickers stay under Telegram's strict 64 KB limit.
#[no_mangle]
pub extern "system" fn Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeZopfliCompress(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jbyteArray {
    let raw = match env.convert_byte_array(input) {
        Ok(bytes) => bytes,
        Err(_) => return std::ptr::null_mut(),
    };

    let mut out = Vec::new();
    let opts = Options::default();
    if zopfli::compress(opts, Format::Gzip, &raw[..], &mut out).is_err() {
        return std::ptr::null_mut();
    }

    match env.byte_array_from_slice(&out) {
        Ok(arr) => arr.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

/// JNI entry point:
/// com.mgneg.tgsstudio.engine.TgradishNativeBridge.nativeConvertPixelArtToTgs(byte[] mediaBytes) -> byte[]
///
/// Decodes an uploaded GIF / PNG / WebP / JPEG image into a compact 512x512 Telegram .tgs
/// vector animation using quantized horizontal run-length rectangles + Zopfli GZIP compression.
#[no_mangle]
pub extern "system" fn Java_com_mgneg_tgsstudio_engine_TgradishNativeBridge_nativeConvertPixelArtToTgs(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jbyteArray {
    let raw = match env.convert_byte_array(input) {
        Ok(bytes) => bytes,
        Err(_) => return std::ptr::null_mut(),
    };

    let img = match image::load_from_memory(&raw) {
        Ok(i) => i.resize_exact(24, 24, image::imageops::FilterType::Nearest).to_rgba8(),
        Err(_) => return std::ptr::null_mut(),
    };

    // Build compact Lottie 5.5.2 JSON with run-length merged pixel rectangles
    let cell = 512.0 / 24.0;
    let mut groups = Vec::new();
    for y in 0..24u32 {
        let mut x = 0u32;
        while x < 24 {
            let px = img.get_pixel(x, y);
            if px[3] < 40 {
                x += 1;
                continue;
            }
            // Quantize color to 4-bit per channel for compact RLE runs
            let qr = (px[0] / 32) * 32;
            let qg = (px[1] / 32) * 32;
            let qb = (px[2] / 32) * 32;
            let start_x = x;
            while x < 24 {
                let n = img.get_pixel(x, y);
                if n[3] < 40 || (n[0] / 32) * 32 != qr || (n[1] / 32) * 32 != qg || (n[2] / 32) * 32 != qb {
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
                run_w + 0.6,
                cell + 0.6,
                cx,
                cy,
                r,
                g,
                b
            ));
        }
    }

    let lottie_json = format!(
        r#"{{"tgs":1,"v":"5.5.2","fr":60,"ip":0,"op":120,"w":512,"h":512,"nm":"tgradish_pixel","ddd":0,"assets":[],"layers":[{{"ddd":0,"ind":1,"ty":4,"nm":"PixelArt","sr":1,"ks":{{"o":{{"a":0,"k":100}},"r":{{"a":0,"k":0}},"p":{{"a":0,"k":[256,256,0]}},"a":{{"a":0,"k":[0,0,0]}},"s":{{"a":1,"k":[{{"t":0,"s":[100,100,100],"o":{{"x":[0.35,0.35,0.35],"y":[0,0,0]}},"i":{{"x":[0.65,0.65,0.65],"y":[1,1,1]}}}},{{"t":60,"s":[108,108,100],"o":{{"x":[0.35,0.35,0.35],"y":[0,0,0]}},"i":{{"x":[0.65,0.65,0.65],"y":[1,1,1]}}}},{{"t":120,"s":[100,100,100]}}]}}}},"ao":0,"shapes":[{}],"ip":0,"op":120,"st":0,"bm":0}}]}}"#,
        groups.join(",")
    );

    let mut gz = Vec::new();
    let mut opts = Options::default();
    opts.iteration_count = std::num::NonZeroU64::new(5).unwrap();
    if zopfli::compress(opts, Format::Gzip, lottie_json.as_bytes(), &mut gz).is_err() {
        let mut enc = flate2::write::GzEncoder::new(Vec::new(), flate2::Compression::best());
        let _ = enc.write_all(lottie_json.as_bytes());
        gz = enc.finish().unwrap_or_default();
    }

    match env.byte_array_from_slice(&gz) {
        Ok(arr) => arr.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}
