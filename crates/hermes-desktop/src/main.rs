//! 桌面 smoke harness。
//!
//! 这里导出可见 SVG 帧，验证时间推进、轨道分配和基础渲染输出。

use hermes_core::{
    Danmaku, DanmakuKind, EngineConfig, HermesEngine, Rgba8, TextMeasurement, TextStyle,
};
use std::fs;
use std::path::{Path, PathBuf};

fn main() {
    let viewport_width_px = 960.0;
    let viewport_height_px = 540.0;
    let mut engine = HermesEngine::new(EngineConfig::new(viewport_width_px, viewport_height_px));

    engine.enqueue(Danmaku::new(
        "Hermes 中文弹幕 atlas",
        0,
        4_000,
        TextMeasurement::new(0.0, 0.0),
        TextStyle::default(),
    ));
    engine.enqueue(Danmaku::new(
        "Cross-platform native smoke test",
        600,
        4_500,
        TextMeasurement::new(480.0, 40.0),
        TextStyle::default(),
    ));
    engine.enqueue(Danmaku::new(
        "Track allocation snapshot",
        1_200,
        3_800,
        TextMeasurement::new(360.0, 40.0),
        TextStyle::default(),
    ));
    engine.enqueue(
        Danmaku::new(
            "Pinned top message",
            400,
            2_800,
            TextMeasurement::new(320.0, 40.0),
            TextStyle::default(),
        )
        .with_kind(DanmakuKind::Top),
    );
    engine.enqueue(
        Danmaku::new(
            "Pinned bottom message",
            800,
            2_800,
            TextMeasurement::new(360.0, 40.0),
            TextStyle::default(),
        )
        .with_kind(DanmakuKind::Bottom),
    );
    engine.enqueue(
        Danmaku::new(
            "Left to right lane",
            1_000,
            3_600,
            TextMeasurement::new(300.0, 40.0),
            TextStyle::default(),
        )
        .with_kind(DanmakuKind::ScrollLr),
    );

    let output_dir = PathBuf::from("target/hermes-desktop-smoke");
    fs::create_dir_all(&output_dir).expect("create desktop smoke output dir");

    for timestamp_ms in [0_u64, 600, 1_200, 2_000, 3_200, 4_800] {
        let snapshot = engine.update(timestamp_ms);
        println!("{}", engine.describe());
        for item in &snapshot.active {
            println!(
                "  lane={} x={:.1} y={:.1} text={}",
                item.lane, item.x_px, item.y_px, item.text
            );
        }
        let packet = engine.render_packet();
        assert!(!packet.instances.is_empty(), "active frame must contain glyph instances");
        println!(
            "  render quads={} batches={} atlas_pages={}",
            packet.instances.len(),
            packet.batches.len(),
            packet.atlas_pages.len()
        );

        let frame_path = output_dir.join(format!("frame-{timestamp_ms:04}.svg"));
        write_svg_frame(&snapshot, &frame_path);
        println!("  svg={}", frame_path.display());
    }
}

fn write_svg_frame(snapshot: &hermes_core::FrameSnapshot, path: &Path) {
    let width = snapshot.viewport_width_px.max(1.0);
    let height = snapshot.viewport_height_px.max(1.0);
    let mut svg = String::new();
    svg.push_str("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
    svg.push_str(&format!(
        "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"{width:.0}\" height=\"{height:.0}\" viewBox=\"0 0 {width:.0} {height:.0}\">\n"
    ));
    svg.push_str("  <rect width=\"100%\" height=\"100%\" fill=\"#10141d\" />\n");
    svg.push_str("  <rect x=\"0\" y=\"0\" width=\"100%\" height=\"56\" fill=\"#0b0f16\" opacity=\"0.9\" />\n");
    svg.push_str(&format!(
        "  <text x=\"24\" y=\"36\" fill=\"#d7e3ff\" font-size=\"24\" font-family=\"sans-serif\">Hermes smoke frame {} ms</text>\n",
        snapshot.timestamp_ms
    ));

    for item in &snapshot.active {
        let x = item.x_px.max(-item.width_px);
        let y = item.y_px.max(0.0);
        let baseline_y = y + item.style.font_size_px;
        svg.push_str(&format!(
            "  <rect x=\"{x:.1}\" y=\"{y:.1}\" width=\"{w:.1}\" height=\"{h:.1}\" fill=\"#1f2633\" opacity=\"0.18\" rx=\"4\" />\n",
            w = item.width_px,
            h = item.height_px
        ));

        if let Some(stroke) = item.style.stroke {
            svg.push_str(&format!(
                "  <text x=\"{x:.1}\" y=\"{baseline_y:.1}\" fill=\"{}\" stroke=\"{}\" stroke-width=\"{:.1}\" paint-order=\"stroke\" font-size=\"{:.1}\" font-family=\"sans-serif\">{}</text>\n",
                rgba_css(item.style.fill),
                rgba_css(stroke.color),
                stroke.width_px,
                item.style.font_size_px,
                escape_xml(&item.text),
            ));
        } else {
            svg.push_str(&format!(
                "  <text x=\"{x:.1}\" y=\"{baseline_y:.1}\" fill=\"{}\" font-size=\"{:.1}\" font-family=\"sans-serif\">{}</text>\n",
                rgba_css(item.style.fill),
                item.style.font_size_px,
                escape_xml(&item.text),
            ));
        }
    }

    svg.push_str("</svg>\n");
    fs::write(path, svg).expect("write svg frame");
}

fn rgba_css(color: Rgba8) -> String {
    format!(
        "rgba({}, {}, {}, {:.3})",
        color.r,
        color.g,
        color.b,
        f32::from(color.a) / 255.0
    )
}

fn escape_xml(input: &str) -> String {
    input
        .replace('&', "&amp;")
        .replace('<', "&lt;")
        .replace('>', "&gt;")
        .replace('"', "&quot;")
        .replace('\'', "&apos;")
}
