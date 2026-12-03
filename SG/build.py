"""
Builds the study guide.

  _authoring/*.md  --(expand @@CODE directives with real source lines)-->  markdown/*.md
  markdown/*.md    --(markdown -> HTML -> headless Chrome/Edge)-->        pdf/*.pdf
  + pdf/ALL_COMPLETE_STUDY_GUIDE.pdf (everything in one file)

Directive (on its own line in an authoring file):
    @@CODE model/Brush.java 36-68
expands to a fenced code block of exactly those lines (with real line numbers),
read from src/main/java/src/<path>.

Run:  python Study_Guide/build.py
"""
import os, re, subprocess, sys, glob, html
import markdown

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(os.path.dirname(HERE), "src", "main", "java", "src")
AUTH = os.path.join(HERE, "_authoring")
MD = os.path.join(HERE, "markdown")
PDF = os.path.join(HERE, "pdf")
TMP = os.path.join(HERE, "_html_tmp")

BROWSERS = [
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
]

CSS = """
@page { size: A4; margin: 16mm 14mm; }
body { font-family: 'Segoe UI', Arial, sans-serif; font-size: 10.5pt; line-height: 1.45; color: #1a1a1a; }
h1 { font-size: 22pt; border-bottom: 3px solid #2b5fb4; padding-bottom: 4px; color: #123a7a; page-break-before: auto; }
h2 { font-size: 15pt; color: #123a7a; border-bottom: 1px solid #c9d6ee; padding-bottom: 2px; margin-top: 22px; }
h3 { font-size: 12pt; color: #2b5fb4; margin-top: 16px; }
h4 { font-size: 11pt; color: #444; }
pre { background: #f5f7fa; border: 1px solid #d6dce6; border-left: 4px solid #2b5fb4; padding: 6px 8px;
      font-family: Consolas, 'Courier New', monospace; font-size: 8.3pt; line-height: 1.3;
      white-space: pre-wrap; word-wrap: break-word; page-break-inside: auto; }
code { font-family: Consolas, 'Courier New', monospace; font-size: 9pt; background: #eef1f6; padding: 0 3px; border-radius: 3px; }
pre code { background: none; padding: 0; font-size: inherit; }
table { border-collapse: collapse; width: 100%; margin: 8px 0; font-size: 9.5pt; }
th, td { border: 1px solid #c3cbd9; padding: 4px 6px; vertical-align: top; }
th { background: #e6edf9; text-align: left; }
blockquote { border-left: 4px solid #e0a82e; background: #fff8e6; margin: 8px 0; padding: 4px 12px; }
li { margin: 2px 0; }
hr { border: 0; border-top: 1px solid #ccc; margin: 18px 0; }
"""

def expand(text):
    def repl(m):
        rel, a, b = m.group(1), int(m.group(2)), int(m.group(3))
        path = os.path.join(SRC, *rel.split("/"))
        with open(path, encoding="utf-8") as f:
            lines = f.read().replace("\t", "    ").split("\n")
        chunk = lines[a - 1:b]
        w = len(str(b))
        body = "\n".join(f"{a + i:>{w}} | {l}" for i, l in enumerate(chunk))
        return f"```java\n// {rel}  (lines {a}-{b})\n{body}\n```"
    return re.sub(r"^@@CODE\s+(\S+)\s+(\d+)-(\d+)\s*$", repl, text, flags=re.M)

def fix_lists(text):
    """Python-Markdown needs a blank line before a list; insert one where missing (outside code fences)."""
    out, in_fence, prev = [], False, ""
    item = re.compile(r"^\s*([-*]|\d+\.)\s")
    for line in text.split("\n"):
        if line.startswith("```"):
            in_fence = not in_fence
        elif (not in_fence and item.match(line) and prev.strip()
                and not item.match(prev)
                and not prev.startswith((" ", "\t", "|", "#", ">"))):
            out.append("")
        out.append(line)
        prev = line
    return "\n".join(out)

def to_html(md_text, title):
    md_text = fix_lists(md_text)
    body = markdown.markdown(md_text, extensions=["fenced_code", "tables", "sane_lists", "toc"])
    return f"<!doctype html><html><head><meta charset='utf-8'><title>{html.escape(title)}</title><style>{CSS}</style></head><body>{body}</body></html>"

def browser():
    for b in BROWSERS:
        if os.path.exists(b):
            return b
    sys.exit("No Edge/Chrome found for PDF export")

def html_to_pdf(html_path, pdf_path):
    url = "file:///" + html_path.replace("\\", "/")
    subprocess.run([browser(), "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    f"--print-to-pdf={pdf_path}", url], check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=180)

def main():
    for d in (MD, PDF, TMP):
        os.makedirs(d, exist_ok=True)
    files = sorted(glob.glob(os.path.join(AUTH, "*.md")))
    combined = []
    for f in files:
        name = os.path.basename(f)
        with open(f, encoding="utf-8") as fh:
            out = expand(fh.read())
        with open(os.path.join(MD, name), "w", encoding="utf-8") as fh:
            fh.write(out)
        combined.append(out)
        hp = os.path.join(TMP, name[:-3] + ".html")
        with open(hp, "w", encoding="utf-8") as fh:
            fh.write(to_html(out, name))
        html_to_pdf(hp, os.path.join(PDF, name[:-3] + ".pdf"))
        print("built", name)
    big = "\n\n<div style='page-break-before:always'></div>\n\n".join(combined)
    with open(os.path.join(MD, "ALL_COMPLETE_STUDY_GUIDE.md"), "w", encoding="utf-8") as fh:
        fh.write("\n\n---\n\n".join(combined))
    hp = os.path.join(TMP, "complete.html")
    with open(hp, "w", encoding="utf-8") as fh:
        fh.write(to_html(big, "Complete Study Guide"))
    html_to_pdf(hp, os.path.join(PDF, "ALL_COMPLETE_STUDY_GUIDE.pdf"))
    print("built complete guide")

if __name__ == "__main__":
    main()
