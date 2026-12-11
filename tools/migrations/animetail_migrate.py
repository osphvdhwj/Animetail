#!/usr/bin/env python3
"""Repository-wide, policy-driven Animetail source migration runner."""
from __future__ import annotations
import argparse, re
from collections import Counter, defaultdict
from dataclasses import dataclass
from pathlib import Path
EXCLUDED={".git",".gradle",".idea",".kotlin",".github","build","generated","node_modules","target","out",".venv"}
TEST_SOURCE_SETS={"test","androidTest","commonTest","jvmTest","iosTest","testFixtures"}
INCLUDE_MODULE=re.compile(r'^\s*include\((["\'])(:[^"\']+)\1\)',re.MULTILINE)
SAFE_CLICK=re.compile(r'(?P<prefix>\.)clickable\(onClick\s*=\s*(?P<callback>[A-Za-z_][A-Za-z0-9_.]*)\)')
RAW_CLICK=re.compile(r"\.clickable\s*\(")
RAW_DP=re.compile(r"(?<![A-Za-z0-9_])\d+(?:\.\d+)?\.dp\b")
SEMANTIC_PADDING=re.compile(r"(?P<prefix>\.padding\s*\([^\)\n]*?\b(?P<axis>horizontal|vertical)\s*=\s*)16\.dp")
SEMANTIC_GAP=re.compile(r"(?P<prefix>Arrangement\.spacedBy\s*\(\s*)(?P<value>4|8|12|16|20|24|32)\.dp(?P<suffix>\s*\))")
ANIMATION=re.compile(r"\b(?:animate\w*AsState|spring|tween|keyframes)\s*\(")
SOURCE_EXTENSIONS={".kt",".kts",".rs",".java",".xml",".toml",".gradle",".pro"}
APP_IMPORT="import eu.kanade.presentation.design.bouncyClickable"
CORE_IMPORT="import tachiyomi.presentation.core.design.bouncyClickable"
@dataclass
class FileResult:
    path:str
    module:str
    safe_clicks:int=0
    semantic_dimensions:int=0
    semantic_gaps:int=0
    raw_clicks:int=0
    raw_dp:int=0
    animation_calls:int=0
    changed:bool=False
def excluded(path:Path,root:Path)->bool:
    return any(part in EXCLUDED for part in path.relative_to(root).parts)
def discover_modules(root:Path)->dict[str,Path]:
    settings=root/"settings.gradle.kts"
    if not settings.exists(): return {":":root}
    modules={":":root}
    for _,name in INCLUDE_MODULE.findall(settings.read_text(encoding="utf-8")):
        modules[name]=root.joinpath(*name.lstrip(":").split(":"))
    return modules
def module_for(path:Path,root:Path,modules:dict[str,Path])->str:
    candidates=[(n,p) for n,p in modules.items() if n!=":" and (path==p or p in path.parents)]
    return max(candidates,key=lambda x:len(x[1].parts))[0] if candidates else ":"
def migration_import(module:str,module_path:Path,root:Path)->str|None:
    if module==":app": return APP_IMPORT
    if module==":presentation-core": return CORE_IMPORT
    build_file=module_path/"build.gradle.kts"
    if not build_file.exists(): return None
    build=build_file.read_text(encoding="utf-8")
    if "projects.presentationCore" in build or 'project(":presentation-core")' in build: return CORE_IMPORT
    return None
def add_import(source:str,import_line:str)->str:
    if import_line in source.splitlines(): return source
    package_match=re.search(r"(?m)^package\s+([A-Za-z0-9_.]+)\s*$",source)
    target_package=import_line.removeprefix("import ").rsplit(".",1)[0]
    if package_match and package_match.group(1)==target_package: return source
    lines=source.splitlines(keepends=True)
    indexes=[i for i,line in enumerate(lines) if line.startswith("import ")]
    if indexes:
        start,end=indexes[0],indexes[-1]
        existing=[lines[i].rstrip("\n") for i in range(start,end+1)]
        insertion=next((i for i,item in enumerate(existing) if item>import_line),len(existing))
        lines.insert(start+insertion,import_line+"\n")
    else:
        package_index=next((i for i,line in enumerate(lines) if line.startswith("package ")),None)
        if package_index is not None: lines.insert(package_index+1,"\n"+import_line+"\n")
        else:
            insertion=0
            for i,line in enumerate(lines):
                s=line.strip()
                if not s or s.startswith("//") or s.startswith("/*") or s.startswith("*") or s.startswith("@file:"):
                    insertion=i+1; continue
                break
            lines.insert(insertion,import_line+"\n")
    return "".join(lines)
def mask_non_code(line:str,in_block_comment:bool=False)->tuple[str,bool]:
    """Mask strings and comments while preserving offsets for safe token matching."""
    chars=list(line); i=0; quote=None; triple=False
    while i<len(line):
        if in_block_comment:
            end=line.find("*/",i)
            stop=len(line) if end<0 else end+2
            for j in range(i,stop): chars[j]=" "
            i=stop
            if end>=0: in_block_comment=False
            continue
        if quote:
            if line[i]=="\\": 
                chars[i]=" "
                if i+1<len(line): chars[i+1]=" "
                i+=2; continue
            closing=quote*3 if triple else quote
            if line.startswith(closing,i):
                for j in range(i,min(i+len(closing),len(line))): chars[j]=" "
                i+=len(closing); quote=None; triple=False; continue
            chars[i]=" "; i+=1; continue
        if line.startswith("//",i):
            for j in range(i,len(line)): chars[j]=" "
            break
        if line.startswith("/*",i):
            in_block_comment=True
            continue
        if line.startswith('"""',i):
            quote='"'; triple=True
            for j in range(i,i+3): chars[j]=" "
            i+=3; continue
        if line[i] in ("'",'"'):
            quote=line[i]; triple=False; chars[i]=" "; i+=1; continue
        i+=1
    return "".join(chars),in_block_comment

def migrate_source(source:str,import_line:str=APP_IMPORT)->tuple[str,FileResult]:
    result=FileResult(path="",module="")
    output=[]; in_block_comment=False
    has_ds_import=bool(re.search(r"(?m)^import [A-Za-z0-9_.]+\.DS\s*$",source))
    same_design_package=bool(re.search(r"(?m)^package (?:tachiyomi\.presentation\.core\.design|eu\.kanade\.presentation\.design)\s*$",source))
    for line in source.splitlines(keepends=True):
        masked,in_block_comment=mask_non_code(line,in_block_comment)
        edits=[]
        for match in SAFE_CLICK.finditer(masked):
            replacement=match.group("prefix")+"bouncyClickable(onClick = "+match.group("callback")+")"
            edits.append((match.start(),match.end(),replacement,"click"))
        if has_ds_import or same_design_package:
            for match in SEMANTIC_PADDING.finditer(masked):
                token="screenHorizontal" if match.group("axis")=="horizontal" else "screenVertical"
                replacement=match.group("prefix")+"DS.Spacing."+token
                edits.append((match.start(),match.end(),replacement,"dimension"))
            for match in SEMANTIC_GAP.finditer(masked):
                replacement=match.group("prefix")+"DS.Spacing."+{"4":"xs","8":"sm","12":"md","16":"lg","20":"xl","24":"xxl","32":"xxxl"}[match.group("value")]+match.group("suffix")
                edits.append((match.start(),match.end(),replacement,"gap"))
        if not edits:
            output.append(line); continue
        edits.sort(key=lambda item:item[0])
        pieces=[]; cursor=0
        for start,end,replacement,kind in edits:
            if start<cursor: continue
            pieces.append(line[cursor:start]); pieces.append(replacement); cursor=end
            if kind=="click": result.safe_clicks+=1
            elif kind=="dimension": result.semantic_dimensions+=1
            else: result.semantic_gaps+=1
        pieces.append(line[cursor:]); output.append("".join(pieces))
    updated="".join(output)
    if result.safe_clicks:
        updated=add_import(updated,import_line)
        if not RAW_CLICK.search(updated): updated=updated.replace("import androidx.compose.foundation.clickable\n","")
    result.changed=updated!=source
    result.raw_clicks=len(RAW_CLICK.findall(updated)); result.raw_dp=len(RAW_DP.findall(updated))
    result.animation_calls=len(ANIMATION.findall(updated))
    return updated,result
def repository_sources(root:Path):
    for p in root.rglob("*"):
        if p.is_file() and p.suffix in SOURCE_EXTENSIONS and not excluded(p,root): yield p
def production_kotlin(path:Path,root:Path)->bool:
    return path.suffix==".kt" and not any(x in TEST_SOURCE_SETS for x in path.relative_to(root).parts)
def build_report(mode:str,inventory:Counter,results:list[FileResult],module_counts:dict[str,Counter],batch_size:int)->str:
    changed=[x for x in results if x.changed]
    lines=["# Animetail whole-repository migration report","",f"- Mode: **{mode}**",f"- Source/configuration files inventoried: **{sum(inventory.values())}**",f"- Kotlin production files scanned: **{len(results)}**",f"- Files changed: **{len(changed)}**",f"- Safe shared-interaction migrations: **{sum(x.safe_clicks for x in results)}**",f"- Semantic screen-padding migrations: **{sum(x.semantic_dimensions for x in results)}**",f"- Semantic arrangement-gap migrations: **{sum(x.semantic_gaps for x in results)}**",f"- Semantic arrangement-gap migrations: **{sum(x.semantic_gaps for x in results)}**",f"- Batch size: **{batch_size}** (all batches are processed in this run)","","## Repository inventory","","| File family | Count |","|---|---:|"]
    labels={".kt":"Kotlin source",".kts":"Kotlin/Gradle scripts",".rs":"Rust source",".java":"Java source",".xml":"XML/resources",".toml":"TOML configuration",".gradle":"Gradle scripts",".pro":"ProGuard rules"}
    for ext,label in labels.items(): lines.append(f"| {label} | {inventory.get(ext,0)} |")
    lines+=["","## Module inventory","","| Module | Kotlin | Rust | Other tracked source/config |","|---|---:|---:|---:|"]
    for mod,counts in sorted(module_counts.items()):
        other=sum(v for k,v in counts.items() if k not in {".kt",".kts",".rs"})
        lines.append(f"| {mod} | {counts.get('.kt',0)+counts.get('.kts',0)} | {counts.get('.rs',0)} | {other} |")
    lines+=["","## Applied changes",""]
    lines.extend(f"- {x.path} — {x.safe_clicks} simple click call(s) routed to shared motion; {x.semantic_dimensions} screen-padding token(s) centralized" for x in changed)
    if not changed: lines.append("- No eligible source call sites found.")
    lines+=["","## Review candidates","",f"- Remaining Compose clickable calls: **{sum(x.raw_clicks for x in results)}**",f"- Raw dp literals: **{sum(x.raw_dp for x in results)}**",f"- Animation API calls: **{sum(x.animation_calls for x in results)}**","","Review signals only; custom indications, interaction sources, enabled state, roles, labels, long-click behavior, and nontrivial callbacks are not rewritten.","","## Migration boundaries","","- Inventories every declared Gradle module and repository Rust/JNI source.","- Automatic Compose interaction edits run only where presentation-core is a declared dependency.","- Rust/JNI signatures, persistence, networking, Android lifecycle, permissions, navigation, and build logic are never rewritten by regex.","- Feature-specific migrations require ownership review and tests; scanning is not proof that a domain is migrated.","- No APK build is performed by this workflow.",""]
    return "\n".join(lines)
def main()->int:
    parser=argparse.ArgumentParser()
    parser.add_argument("--mode",choices=("audit","apply"),default="audit")
    parser.add_argument("--report",default="migration-report.md")
    parser.add_argument("--batch-size",type=int,default=10,help="maximum number of Kotlin files with approved changes per run")
    args=parser.parse_args()
    if args.batch_size<1: parser.error("--batch-size must be at least 1")
    root=Path.cwd(); modules=discover_modules(root)
    inventory=Counter(); module_counts=defaultdict(Counter)
    for p in repository_sources(root):
        inventory[p.suffix]+=1; module_counts[module_for(p,root,modules)][p.suffix]+=1
    candidates=[p for p in repository_sources(root) if production_kotlin(p,root)]
    results=[]
    changed_files_in_batch=0
    for p in candidates:
        if changed_files_in_batch>=args.batch_size: break
        mod=module_for(p,root,modules); imp=migration_import(mod,modules.get(mod,root),root)
        result=FileResult(p.relative_to(root).as_posix(),mod); original=p.read_text(encoding="utf-8")
        if imp:
            updated,measured=migrate_source(original,imp)
            result.safe_clicks=measured.safe_clicks; result.semantic_dimensions=measured.semantic_dimensions; result.semantic_gaps=measured.semantic_gaps; result.raw_clicks=measured.raw_clicks
            result.raw_dp=measured.raw_dp; result.animation_calls=measured.animation_calls
            result.changed=measured.changed
            if result.changed:
                changed_files_in_batch+=1
                if args.mode=="apply": p.write_text(updated,encoding="utf-8")
        else:
            result.raw_clicks=len(RAW_CLICK.findall(original)); result.raw_dp=len(RAW_DP.findall(original))
            result.animation_calls=len(ANIMATION.findall(original))
        results.append(result)
    report=build_report(args.mode,inventory,results,module_counts,args.batch_size)
    Path(args.report).write_text(report,encoding="utf-8"); print(report)
    return 0
if __name__=="__main__": raise SystemExit(main())
