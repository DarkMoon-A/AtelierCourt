#!/usr/bin/env python3
"""Extract external hyperlinks from the training plan's main Word document."""

import argparse
import json
from pathlib import Path
from urllib.parse import urlsplit
from xml.etree import ElementTree
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_DOCX = ROOT / "docs" / "体能与综合素质训练计划.docx"
DEFAULT_OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "seed_exercise_media.json"
WORD = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
OFFICE_REL = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}"
PACKAGE_REL = "{http://schemas.openxmlformats.org/package/2006/relationships}"

EXERCISE_IDS = {
    "哑铃杯式深蹲": "goblet_squat",
    "上斜凳胸托哑铃划船": "incline_db_chest_supported_row",
    "器械胸推": "machine_chest_press",
    "侧桥": "side_plank",
    "哑铃过头臂屈伸": "db_overhead_extension",
    "腿举": "leg_press",
    "坐姿腿弯举": "seated_leg_curl",
    "低台阶登阶": "low_step_up",
    "站姿提踵": "standing_calf_raise",
    "绳索抗旋转推": "pallof_press",
    "胸托划船": "chest_supported_row",
    "对握高位下拉": "neutral_lat_pulldown",
    "窄距对握坐姿划船": "narrow_seated_row",
    "反向飞鸟": "reverse_fly",
    "杠铃平板卧推": "barbell_bench_press",
    "器械肩推": "machine_shoulder_press",
    "侧平举": "lateral_raise",
    "绳索下压": "triceps_pushdown",
    "绳索过头臂屈伸": "overhead_cable_extension",
}
SWAP_LABELS = {
    "腿举机": "哑铃杯式深蹲",
    "胸托划船器": "上斜凳胸托哑铃划船",
    "卧推台": "器械胸推",
    "龙门架核心": "侧桥",
    "龙门架三头": "哑铃过头臂屈伸",
}
REFERENCE_TOPICS = {
    "Cochrane 拉伸与运动后酸痛综述": "WARMUP_AND_STRETCH",
    "美国心脏协会热身与放松指南": "WARMUP_AND_STRETCH",
    "Mayo Clinic 小腿与大腿前侧图解": "WARMUP_AND_STRETCH",
    "Mayo Clinic 肩后侧、三头和胸部视频": "WARMUP_AND_STRETCH",
    "蛋白质摄入研究": "NUTRITION",
    "ISSN 营养时机立场文件": "NUTRITION",
    "器械与自由重量对照试验": "PROGRAMMING",
    "坐姿腿弯举试验": "PROGRAMMING",
    "过头三头伸展试验": "PROGRAMMING",
    "ACSM 抗阻训练立场文件": "PROGRAMMING",
    "组间休息试验": "PROGRAMMING",
    "运动后酸痛": "PROGRAMMING",
    "CDC 异常症状": "PROGRAMMING",
}


def word_text(element):
    return "".join(node.text or "" for node in element.iter(WORD + "t")).strip()


def external_links(relationships):
    targets = {}
    for rel in relationships.iter(PACKAGE_REL + "Relationship"):
        if (rel.get("TargetMode") != "External"
                or not rel.get("Type", "").endswith("/hyperlink")):
            continue
        target = rel.attrib["Target"]
        parsed = urlsplit(target)
        if parsed.scheme in {"https", "http"} and parsed.netloc:
            targets[rel.attrib["Id"]] = target
    return targets


def exercise_label(label, row):
    if label == "器械胸推示范":
        return "器械胸推"
    if row is not None:
        first_cell = row.find(WORD + "tc")
        if first_cell is not None:
            name = word_text(first_cell)
            matched = SWAP_LABELS.get("".join(name.split()), name)
            if matched in EXERCISE_IDS:
                return matched
    return None


def extract_links(docx):
    with ZipFile(docx) as archive:
        relationships = ElementTree.fromstring(archive.read("word/_rels/document.xml.rels"))
        document = ElementTree.fromstring(archive.read("word/document.xml"))

    targets = external_links(relationships)
    # Keep occurrence order and labels, including links reused for different exercises.
    parent = {child: element for element in document.iter() for child in element}
    result = []
    for hyperlink in document.iter(WORD + "hyperlink"):
        rel_id = hyperlink.get(OFFICE_REL + "id")
        if rel_id not in targets:
            continue
        row = parent.get(hyperlink)
        while row is not None and row.tag != WORD + "tr":
            row = parent.get(row)
        label = word_text(hyperlink)
        exercise = exercise_label(label, row)
        item = {
            "relationshipId": rel_id,
            "label": label or targets[rel_id],
            "url": targets[rel_id],
            "topic": "EXERCISE_DEMO" if exercise else REFERENCE_TOPICS.get(label, "GENERAL"),
        }
        if exercise:
            item.update(exerciseId=EXERCISE_IDS[exercise], exerciseName=exercise)
        result.append(item)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--docx", type=Path, default=DEFAULT_DOCX)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()
    try:
        links = extract_links(args.docx)
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with args.output.open("w", encoding="utf-8", newline="\n") as output:
            json.dump(links, output, ensure_ascii=False, indent=2)
            output.write("\n")
    except (OSError, KeyError, ValueError, BadZipFile, ElementTree.ParseError) as exc:
        parser.exit(1, f"Could not extract hyperlinks: {exc}\n")
    print(f"Extracted {len(links)} external hyperlinks.")


if __name__ == "__main__":
    main()
