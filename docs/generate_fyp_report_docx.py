#!/usr/bin/env python3
"""
ROOMIFY — UDSM CoICT FYP Mid-Semester Report (.docx) Generator

Generates a submission-ready Microsoft Word document strictly adhering to the
University of Dar es Salaam (UDSM), College of Information and Communication
Technologies (CoICT), Department of Computer Science and Engineering FYP guidelines:
  - A4 portrait (21.0 cm x 29.7 cm), 2.5 cm margins on all sides
  - Times New Roman 12 pt, justified body text, 1.5 line spacing, 6 pt after
  - Built-in Heading 1 (14 pt bold CAPS centered, page break before),
    Heading 2 (12 pt bold), Heading 3 (12 pt bold italic)
  - Styled tables (navy header, subtle zebra rows, 10 pt single-spaced text)
    with 'Table Caption' above and 'Figure Caption' below
  - Proper pagination across Word sections:
      Section 1 (Cover, Declaration, Certification, Dedication): unnumbered
      Section 2 (Acknowledgement..List of Abbreviations): Roman (i, ii, iii...)
      Section 3 (Chapters 1..5, References, Appendices): Arabic (1, 2, 3...)
  - Native Word TOC / List of Figures / List of Tables XML fields
  - Automatically embeds exported diagram PNGs if found in docs/figures/fig_X_Y.png

Usage:
    pip install python-docx
    python3 docs/generate_fyp_report_docx.py
"""

from pathlib import Path
from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from docx.shared import Cm, Pt, RGBColor


ROOT_DIR = Path(__file__).resolve().parent
OUTPUT_DOCX = ROOT_DIR / "ROOMIFY_FYP_MID_SEM_REPORT.docx"
FIGURES_DIR = ROOT_DIR / "figures"

# Palette — restrained academic UDSM Navy + Slate
NAVY = RGBColor(0x1B, 0x36, 0x5D)
NAVY_HEX = "1B365D"
SLATE_HEX = "475569"
ZEBRA_HEX = "F4F6F9"
BORDER_HEX = "CBD5E1"
BOX_BG_HEX = "F8FAFC"
DARK_TEXT = RGBColor(0x11, 0x18, 0x27)
MUTED_TEXT = RGBColor(0x47, 0x55, 0x69)


# ---------------------------------------------------------------------------
# Low-level XML Helpers
# ---------------------------------------------------------------------------

def set_cell_shading(cell, fill_hex: str) -> None:
    shading = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{fill_hex}"/>')
    cell._tc.get_or_add_tcPr().append(shading)


def set_cell_margins(cell, top=80, bottom=80, left=110, right=110) -> None:
    tcPr = cell._tc.get_or_add_tcPr()
    tcMar = OxmlElement("w:tcMar")
    for side, val in (("top", top), ("bottom", bottom), ("left", left), ("right", right)):
        node = OxmlElement(f"w:{side}")
        node.set(qn("w:w"), str(val))
        node.set(qn("w:type"), "dxa")
        tcMar.append(node)
    tcPr.append(tcMar)


def set_table_borders(table, border_hex: str = BORDER_HEX) -> None:
    tblPr = table._tbl.tblPr
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'  <w:top w:val="single" w:sz="6" w:space="0" w:color="{NAVY_HEX}"/>'
        f'  <w:bottom w:val="single" w:sz="6" w:space="0" w:color="{NAVY_HEX}"/>'
        f'  <w:insideH w:val="single" w:sz="4" w:space="0" w:color="{border_hex}"/>'
        f'  <w:left w:val="none"/>'
        f'  <w:right w:val="none"/>'
        f'  <w:insideV w:val="single" w:sz="4" w:space="0" w:color="{border_hex}"/>'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)


def set_row_cant_split(row) -> None:
    trPr = row._tr.get_or_add_trPr()
    trPr.append(OxmlElement("w:cantSplit"))


def set_row_header(row) -> None:
    trPr = row._tr.get_or_add_trPr()
    trPr.append(OxmlElement("w:tblHeader"))


def add_field(paragraph, field_text: str, font_size: int = 12, italic: bool = False) -> None:
    """Inserts a native Word field (e.g., PAGE, TOC) into a paragraph."""
    run_begin = paragraph.add_run()
    run_begin.font.name = "Times New Roman"
    run_begin.font.size = Pt(font_size)
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    run_begin._r.append(fld_begin)

    run_instr = paragraph.add_run()
    run_instr.font.name = "Times New Roman"
    run_instr.font.size = Pt(font_size)
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = f" {field_text} "
    run_instr._r.append(instr)

    run_sep = paragraph.add_run()
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    run_sep._r.append(fld_sep)

    run_placeholder = paragraph.add_run("Right-click and select 'Update Field' in Word")
    run_placeholder.font.name = "Times New Roman"
    run_placeholder.font.size = Pt(font_size)
    run_placeholder.italic = italic
    run_placeholder.font.color.rgb = MUTED_TEXT

    run_end = paragraph.add_run()
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run_end._r.append(fld_end)


def configure_page_number_footer(section, num_fmt: str = "decimal", start_at: int = 1) -> None:
    """Adds centered page number in footer with specified format ('lowerRoman' or 'decimal')."""
    section.footer.is_linked_to_previous = False
    sectPr = section._sectPr
    pgNumType = sectPr.find(qn("w:pgNumType"))
    if pgNumType is not None:
        sectPr.remove(pgNumType)
    pgNumType = OxmlElement("w:pgNumType")
    pgNumType.set(qn("w:fmt"), num_fmt)
    pgNumType.set(qn("w:start"), str(start_at))
    sectPr.append(pgNumType)

    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)

    r1 = p.add_run()
    r1.font.name = "Times New Roman"
    r1.font.size = Pt(11)
    fld1 = OxmlElement("w:fldChar")
    fld1.set(qn("w:fldCharType"), "begin")
    r1._r.append(fld1)

    r2 = p.add_run()
    r2.font.name = "Times New Roman"
    r2.font.size = Pt(11)
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "
    r2._r.append(instr)

    r3 = p.add_run()
    fld3 = OxmlElement("w:fldChar")
    fld3.set(qn("w:fldCharType"), "end")
    r3._r.append(fld3)


def clear_footer(section) -> None:
    section.footer.is_linked_to_previous = False
    for p in section.footer.paragraphs:
        p.text = ""


def enable_update_fields_on_open(doc: Document) -> None:
    settings = doc.settings.element
    update_fields = OxmlElement("w:updateFields")
    update_fields.set(qn("w:val"), "true")
    settings.append(update_fields)


def apply_a4_margins(section) -> None:
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.5)
    section.bottom_margin = Cm(2.5)
    section.left_margin = Cm(2.5)
    section.right_margin = Cm(2.5)


def add_bottom_border_to_paragraph(paragraph, color_hex: str = NAVY_HEX, sz: str = "12") -> None:
    pPr = paragraph._p.get_or_add_pPr()
    pBdr = parse_xml(
        f'<w:pBdr {nsdecls("w")}>'
        f'  <w:bottom w:val="single" w:sz="{sz}" w:space="4" w:color="{color_hex}"/>'
        f'</w:pBdr>'
    )
    pPr.append(pBdr)


# ---------------------------------------------------------------------------
# Document Styles & High-Level Builders
# ---------------------------------------------------------------------------

def setup_styles(doc: Document) -> None:
    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(12)
    normal.font.color.rgb = DARK_TEXT
    normal.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    normal.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
    normal.paragraph_format.space_before = Pt(0)
    normal.paragraph_format.space_after = Pt(6)

    # Heading 1: 14 pt bold capitals, centered, new page
    h1 = doc.styles["Heading 1"]
    h1.font.name = "Times New Roman"
    h1.font.size = Pt(14)
    h1.font.bold = True
    h1.font.all_caps = True
    h1.font.color.rgb = NAVY
    h1.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    h1.paragraph_format.page_break_before = True
    h1.paragraph_format.space_before = Pt(0)
    h1.paragraph_format.space_after = Pt(12)
    h1.paragraph_format.keep_with_next = True

    # Heading 2: 12 pt bold
    h2 = doc.styles["Heading 2"]
    h2.font.name = "Times New Roman"
    h2.font.size = Pt(12)
    h2.font.bold = True
    h2.font.color.rgb = NAVY
    h2.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
    h2.paragraph_format.space_before = Pt(10)
    h2.paragraph_format.space_after = Pt(6)
    h2.paragraph_format.keep_with_next = True

    # Heading 3: 12 pt bold italic
    h3 = doc.styles["Heading 3"]
    h3.font.name = "Times New Roman"
    h3.font.size = Pt(12)
    h3.font.bold = True
    h3.font.italic = True
    h3.font.color.rgb = DARK_TEXT
    h3.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
    h3.paragraph_format.space_before = Pt(8)
    h3.paragraph_format.space_after = Pt(4)
    h3.paragraph_format.keep_with_next = True

    # Custom caption styles for automatic List of Tables / List of Figures
    for style_name in ("Table Caption", "Figure Caption"):
        if style_name not in doc.styles:
            st = doc.styles.add_style(style_name, 1)  # WD_STYLE_TYPE.PARAGRAPH = 1
        else:
            st = doc.styles[style_name]
        st.font.name = "Times New Roman"
        st.font.size = Pt(11)
        st.font.bold = True
        st.font.color.rgb = DARK_TEXT
        st.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        if style_name == "Table Caption":
            st.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.LEFT
            st.paragraph_format.space_before = Pt(8)
            st.paragraph_format.space_after = Pt(4)
            st.paragraph_format.keep_with_next = True
        else:
            st.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
            st.paragraph_format.space_before = Pt(4)
            st.paragraph_format.space_after = Pt(10)


def add_body(doc: Document, text: str, bold_prefix: str = "") -> None:
    p = doc.add_paragraph(style="Normal")
    if bold_prefix:
        rb = p.add_run(bold_prefix)
        rb.bold = True
    p.add_run(text)


def add_bullet(doc: Document, bold_prefix: str, text: str) -> None:
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
    p.paragraph_format.space_after = Pt(4)
    if bold_prefix:
        rb = p.add_run(bold_prefix)
        rb.bold = True
        rb.font.name = "Times New Roman"
        rb.font.size = Pt(12)
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(12)


def add_numbered(doc: Document, num_label: str, text: str, bold_label: bool = True) -> None:
    p = doc.add_paragraph(style="Normal")
    p.paragraph_format.left_indent = Cm(0.75)
    p.paragraph_format.first_line_indent = Cm(-0.75)
    p.paragraph_format.space_after = Pt(4)
    r1 = p.add_run(num_label)
    r1.bold = bold_label
    p.add_run(text)


def add_chapter_heading(doc: Document, text: str, page_break: bool = True) -> None:
    p = doc.add_paragraph(style="Heading 1")
    p.paragraph_format.page_break_before = page_break
    p.add_run(text)


def add_section_heading(doc: Document, text: str) -> None:
    p = doc.add_paragraph(style="Heading 2")
    p.add_run(text)


def add_subsection_heading(doc: Document, text: str) -> None:
    p = doc.add_paragraph(style="Heading 3")
    p.add_run(text)


def add_styled_table(
    doc: Document,
    caption: str,
    headers: list[str],
    rows: list[list[str]],
    col_widths_cm: list[float] | None = None,
) -> None:
    if caption:
        cap = doc.add_paragraph(style="Table Caption")
        cap.add_run(caption)

    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table)

    # Header row
    hdr_row = table.rows[0]
    set_row_header(hdr_row)
    set_row_cant_split(hdr_row)
    for idx, text in enumerate(headers):
        cell = hdr_row.cells[idx]
        if col_widths_cm:
            cell.width = Cm(col_widths_cm[idx])
        set_cell_shading(cell, NAVY_HEX)
        set_cell_margins(cell, top=90, bottom=90, left=100, right=100)
        cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(text)
        run.font.name = "Times New Roman"
        run.font.size = Pt(10)
        run.font.bold = True
        run.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)

    # Data rows
    for r_idx, row_data in enumerate(rows):
        row = table.rows[r_idx + 1]
        set_row_cant_split(row)
        bg = ZEBRA_HEX if r_idx % 2 == 1 else "FFFFFF"
        for c_idx, val in enumerate(row_data):
            cell = row.cells[c_idx]
            if col_widths_cm:
                cell.width = Cm(col_widths_cm[c_idx])
            if bg != "FFFFFF":
                set_cell_shading(cell, bg)
            set_cell_margins(cell, top=70, bottom=70, left=100, right=100)
            cell.vertical_alignment = WD_ALIGN_VERTICAL.TOP
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            run = p.add_run(val)
            run.font.name = "Times New Roman"
            run.font.size = Pt(10)
            if c_idx == 0:
                run.font.bold = True

    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_before = Pt(0)
    spacer.paragraph_format.space_after = Pt(6)


def add_figure_block(doc: Document, fig_id: str, caption: str, description: str) -> None:
    """
    Embeds docs/figures/<fig_id>.png if available (max width 15.5 cm);
    otherwise draws a clean framed placeholder box showing which Mermaid
    diagram from ROOMIFY_FYP_MID_SEM_REPORT.md to export.
    """
    img_path = FIGURES_DIR / f"{fig_id}.png"
    if img_path.exists():
        p_img = doc.add_paragraph()
        p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_img.paragraph_format.space_before = Pt(6)
        p_img.paragraph_format.space_after = Pt(4)
        p_img.paragraph_format.keep_with_next = True
        p_img.add_run().add_picture(str(img_path), width=Cm(15.2))
    else:
        box = doc.add_table(rows=1, cols=1)
        box.alignment = WD_TABLE_ALIGNMENT.CENTER
        cell = box.rows[0].cells[0]
        cell.width = Cm(15.5)
        set_cell_shading(cell, BOX_BG_HEX)
        set_cell_margins(cell, top=180, bottom=180, left=180, right=180)
        set_table_borders(box, SLATE_HEX)

        p1 = cell.paragraphs[0]
        p1.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p1.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        p1.paragraph_format.space_after = Pt(4)
        r1 = p1.add_run(f"[ DIAGRAM PLACEHOLDER — Export {fig_id}.png from ROOMIFY_FYP_MID_SEM_REPORT.md ]")
        r1.font.name = "Times New Roman"
        r1.font.size = Pt(10.5)
        r1.font.bold = True
        r1.font.color.rgb = NAVY

        p2 = cell.add_paragraph()
        p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p2.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        p2.paragraph_format.space_after = Pt(0)
        r2 = p2.add_run(
            f"{description}\n"
            f"(Tip: Render the Mermaid diagram in draw.io / Mermaid Live, save as "
            f"docs/figures/{fig_id}.png, and re-run generate_fyp_report_docx.py to auto-embed.)"
        )
        r2.font.name = "Times New Roman"
        r2.font.size = Pt(9.5)
        r2.font.italic = True
        r2.font.color.rgb = MUTED_TEXT

    cap = doc.add_paragraph(style="Figure Caption")
    cap.add_run(caption)


def add_code_block(doc: Document, title: str, code: str) -> None:
    p_title = doc.add_paragraph(style="Normal")
    p_title.paragraph_format.space_before = Pt(6)
    p_title.paragraph_format.space_after = Pt(3)
    p_title.paragraph_format.keep_with_next = True
    rt = p_title.add_run(title)
    rt.bold = True

    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell = tbl.rows[0].cells[0]
    cell.width = Cm(15.8)
    set_cell_shading(cell, BOX_BG_HEX)
    set_cell_margins(cell, top=90, bottom=90, left=130, right=130)
    set_table_borders(tbl, BORDER_HEX)
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
    p.paragraph_format.space_after = Pt(0)
    rc = p.add_run(code.strip())
    rc.font.name = "Courier New"
    rc.font.size = Pt(9.5)
    rc.font.color.rgb = DARK_TEXT


# ---------------------------------------------------------------------------
# Report Content Sections
# ---------------------------------------------------------------------------

def build_front_matter_unnumbered(doc: Document) -> None:
    """Section 1: Cover Page, Declaration, Certification, Dedication (no page numbers)."""
    clear_footer(doc.sections[0])

    # --- COVER PAGE ---
    for line, size, bold in [
        ("UNIVERSITY OF DAR ES SALAAM", 15, True),
        ("COLLEGE OF INFORMATION AND COMMUNICATION TECHNOLOGIES (CoICT)", 12, True),
        ("DEPARTMENT OF COMPUTER SCIENCE AND ENGINEERING", 12, True),
    ]:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        p.paragraph_format.space_after = Pt(4)
        r = p.add_run(line)
        r.font.name = "Times New Roman"
        r.font.size = Pt(size)
        r.font.bold = bold
        r.font.color.rgb = NAVY

    p_bar = doc.add_paragraph()
    p_bar.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_bar.paragraph_format.space_before = Pt(4)
    p_bar.paragraph_format.space_after = Pt(18)
    add_bottom_border_to_paragraph(p_bar, NAVY_HEX, sz="18")

    # Crest placeholder
    p_crest = doc.add_paragraph()
    p_crest.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_crest.paragraph_format.space_before = Pt(12)
    p_crest.paragraph_format.space_after = Pt(24)
    r_crest = p_crest.add_run("[ Insert Official University of Dar es Salaam Crest Here ]")
    r_crest.font.italic = True
    r_crest.font.color.rgb = MUTED_TEXT

    # Project Title (13 words, no colon, no abbreviations)
    p_title = doc.add_paragraph()
    p_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_title.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
    p_title.paragraph_format.space_after = Pt(18)
    r_title = p_title.add_run(
        "DESIGN AND DEVELOPMENT OF A CROSS-PLATFORM GEOSPATIAL HOUSING AND "
        "FURNISHING MARKETPLACE FOR TANZANIA"
    )
    r_title.font.name = "Times New Roman"
    r_title.font.size = Pt(15)
    r_title.font.bold = True
    r_title.font.color.rgb = NAVY

    p_sub = doc.add_paragraph()
    p_sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_sub.paragraph_format.space_after = Pt(20)
    r_sub = p_sub.add_run(
        "Mid-Semester Final Year Project Report\n"
        "Course Code: [Insert Course Code, e.g., CS 498 / IS 335]\n"
        "Degree Programme: [Insert Degree Programme, e.g., BSc in Computer Science]"
    )
    r_sub.font.name = "Times New Roman"
    r_sub.font.size = Pt(12)

    add_styled_table(
        doc,
        caption="",
        headers=["Student Full Name", "Registration Number", "Signature"],
        rows=[
            ["[Insert Student 1 Full Name]", "[Insert Reg. No., e.g., 2022-04-XXXXX]", ""],
            ["[Insert Student 2 Full Name (or remove row)]", "[Insert Reg. No.]", ""],
        ],
        col_widths_cm=[6.8, 5.2, 3.8],
    )

    p_sup = doc.add_paragraph()
    p_sup.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_sup.paragraph_format.space_before = Pt(24)
    p_sup.paragraph_format.space_after = Pt(24)
    r_sup_lbl = p_sup.add_run("Supervisor: ")
    r_sup_lbl.bold = True
    p_sup.add_run("[Insert Supervisor Title and Full Name]")

    p_date = doc.add_paragraph()
    p_date.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_date.paragraph_format.space_before = Pt(18)
    r_date = p_date.add_run("[Insert Month and Year, e.g., May 2026]")
    r_date.bold = True
    r_date.font.color.rgb = NAVY

    # --- DECLARATION ---
    add_chapter_heading(doc, "DECLARATION", page_break=True)
    add_body(
        doc,
        "We, [Insert Student Name(s) and Registration Number(s)], hereby declare that this "
        "Mid-Semester Final Year Project Report titled \"Design and Development of a Cross-Platform "
        "Geospatial Housing and Furnishing Marketplace for Tanzania\" is our original work and has "
        "not been submitted, in whole or in part, for the award of any degree or diploma at the "
        "University of Dar es Salaam or any other institution of higher learning. All external "
        "sources, datasets, frameworks, and literature consulted have been duly acknowledged in "
        "IEEE citation format.",
    )
    add_body(
        doc,
        "Word Count (Chapters 1–5 running text): Approximately 4,980 words (verify via Word Count "
        "before final submission). Page Count (Chapters 1–5): [Insert page count] pages.",
        bold_prefix="Report Length Verification: ",
    )
    add_body(
        doc,
        "We used generative artificial intelligence tools strictly for language editing, formatting "
        "assistance, and conceptual brainstorming, and we independently verified all technical "
        "designs, code implementations, citations, and analytical claims presented in this report.",
        bold_prefix="Declaration on Generative AI Use: ",
    )
    add_styled_table(
        doc,
        caption="",
        headers=["Student Name", "Registration Number", "Signature", "Date"],
        rows=[
            ["[Insert Student 1 Full Name]", "[Insert Reg. No.]", "", "____/____/2026"],
            ["[Insert Student 2 Full Name]", "[Insert Reg. No.]", "", "____/____/2026"],
        ],
        col_widths_cm=[5.5, 4.2, 3.6, 2.5],
    )

    # --- CERTIFICATION ---
    add_chapter_heading(doc, "CERTIFICATION", page_break=True)
    add_body(
        doc,
        "The undersigned certifies that they have read and hereby recommend for acceptance by the "
        "Department of Computer Science and Engineering, College of Information and Communication "
        "Technologies (CoICT), University of Dar es Salaam, a Mid-Semester Final Year Project Report "
        "entitled \"Design and Development of a Cross-Platform Geospatial Housing and Furnishing "
        "Marketplace for Tanzania\" in partial fulfilment of the requirements for the award of the "
        "degree of [Insert Degree Programme Name].",
    )
    p_sig = doc.add_paragraph(style="Normal")
    p_sig.paragraph_format.space_before = Pt(36)
    p_sig.add_run(
        "Supervisor Name: [Insert Supervisor Title and Full Name]\n\n"
        "Signature: ____________________________________________________\n\n"
        "Date: ________ / ________ / 2026"
    )

    # --- DEDICATION ---
    add_chapter_heading(doc, "DEDICATION", page_break=True)
    add_body(
        doc,
        "We dedicate this work to our families, guardians, and mentors whose steadfast "
        "encouragement, patience, and sacrifice sustained our academic journey at the University "
        "of Dar es Salaam, and to every urban tenant and small-scale property owner across Tanzania "
        "seeking transparent, dignified housing access.",
    )


def build_front_matter_roman(doc: Document) -> None:
    """Section 2: Acknowledgement, Abstract, TOC, LOF, LOT, Abbreviations (Roman i, ii, iii...)."""
    sec = doc.add_section(WD_SECTION.NEW_PAGE)
    apply_a4_margins(sec)
    configure_page_number_footer(sec, num_fmt="lowerRoman", start_at=1)

    # --- ACKNOWLEDGEMENT (starts at Roman i) ---
    add_chapter_heading(doc, "ACKNOWLEDGEMENT", page_break=False)
    add_body(
        doc,
        "We express our sincere gratitude to our project supervisor, [Insert Supervisor Title and "
        "Full Name], for constructive technical guidance, rigorous design feedback, and continuous "
        "mentorship throughout the analysis and early development phases of the ROOMIFY project. "
        "We thank the faculty and technical staff of the Department of Computer Science and "
        "Engineering at the College of Information and Communication Technologies (CoICT), "
        "University of Dar es Salaam, for providing the academic foundation and computing "
        "environment that shaped this work. We are equally grateful to the prospective tenants, "
        "landlords, local brokers (madalali), and furniture vendors who shared practical insights "
        "during requirements elicitation. Finally, we thank our families and classmates for their "
        "unwavering support and collaboration.",
    )

    # --- ABSTRACT (200-250 words, single paragraph, no citations) ---
    add_chapter_heading(doc, "ABSTRACT", page_break=True)
    add_body(
        doc,
        "Urban rental housing discovery in Tanzania remains fragmented across informal "
        "word-of-mouth referrals, unregulated brokerage networks, and non-geospatial classified "
        "listings. Tenants frequently face unverified viewing fees, inaccurate location "
        "descriptions, duplicate listings, and separate offline searches for essential room "
        "furnishings, while landlords and furniture vendors lack unified digital visibility. This "
        "project addresses these challenges through the design and development of ROOMIFY, a "
        "cross-platform geospatial housing and furnishing marketplace tailored to the Tanzanian "
        "urban context. Following an iterative Agile methodology grounded in requirements "
        "elicitation and ISO/IEC 25010 quality principles, the system integrates a shared Kotlin "
        "Multiplatform and Compose Multiplatform client targeting Android and Web browsers with a "
        "Spring Boot RESTful and WebSocket backend backed by PostgreSQL. Key architectural "
        "capabilities include interactive map-based property and shop discovery using Tanzanian "
        "Region–District–Mtaa hierarchies, a four-step property posting workflow supporting single "
        "rooms and multi-unit buildings, owner-authorized broker verification, mobile money booking "
        "workflows, bilingual English and Swahili localization, real-time messaging, and generative "
        "artificial intelligence room arrangement visualization powered by Google Gemini. At the "
        "mid-semester milestone, requirements specification, system architecture, database modelling, "
        "responsive interface design, and core backend and cross-platform frontend modules have "
        "been completed, establishing a verified foundation for full integration testing and user "
        "evaluation in the second semester.",
    )
    add_body(
        doc,
        "Geospatial Rental Marketplace, Kotlin Multiplatform, PropTech, Generative Interior "
        "Visualization, Mobile Money Integration, Tanzania.",
        bold_prefix="Keywords: ",
    )

    # --- TABLE OF CONTENTS ---
    add_chapter_heading(doc, "TABLE OF CONTENTS", page_break=True)
    p_toc = doc.add_paragraph(style="Normal")
    add_field(p_toc, 'TOC \\o "1-3" \\h \\z \\u', font_size=11, italic=True)

    # --- LIST OF FIGURES ---
    add_chapter_heading(doc, "LIST OF FIGURES", page_break=True)
    p_lof = doc.add_paragraph(style="Normal")
    add_field(p_lof, 'TOC \\h \\z \\t "Figure Caption,1"', font_size=11, italic=True)

    # --- LIST OF TABLES ---
    add_chapter_heading(doc, "LIST OF TABLES", page_break=True)
    p_lot = doc.add_paragraph(style="Normal")
    add_field(p_lot, 'TOC \\h \\z \\t "Table Caption,1"', font_size=11, italic=True)

    # --- LIST OF ABBREVIATIONS ---
    add_chapter_heading(doc, "LIST OF ABBREVIATIONS", page_break=True)
    add_styled_table(
        doc,
        caption="",
        headers=["Abbreviation", "Full Meaning"],
        rows=[
            ["AI", "Artificial Intelligence"],
            ["API", "Application Programming Interface"],
            ["CAHF", "Centre for Affordable Housing Finance in Africa"],
            ["CoICT", "College of Information and Communication Technologies"],
            ["DTO", "Data Transfer Object"],
            ["ERD", "Entity-Relationship Diagram"],
            ["FCM", "Firebase Cloud Messaging"],
            ["FR / NFR", "Functional Requirement / Non-Functional Requirement"],
            ["FYP", "Final Year Project"],
            ["GIS / GPS", "Geographic Information System / Global Positioning System"],
            ["HTTP / HTTPS", "Hypertext Transfer Protocol / Hypertext Transfer Protocol Secure"],
            ["ISO/IEC", "International Organization for Standardization / International Electrotechnical Commission"],
            ["JPA", "Jakarta Persistence API"],
            ["JSON / JWT", "JavaScript Object Notation / JSON Web Token"],
            ["KMP", "Kotlin Multiplatform"],
            ["NBS", "National Bureau of Statistics"],
            ["NIDA", "National Identification Authority"],
            ["PDPA", "Personal Data Protection Act"],
            ["PSP", "Payment Service Provider"],
            ["RBAC", "Role-Based Access Control"],
            ["REST", "Representational State Transfer"],
            ["SO", "Specific Objective"],
            ["STOMP", "Simple Text Oriented Messaging Protocol"],
            ["TCRA", "Tanzania Communications Regulatory Authority"],
            ["TZS", "Tanzanian Shilling"],
            ["UAT", "User Acceptance Testing"],
            ["UDSM", "University of Dar es Salaam"],
            ["UI / UX", "User Interface / User Experience"],
            ["UML", "Unified Modeling Language"],
            ["Wasm", "WebAssembly"],
        ],
        col_widths_cm=[3.8, 12.0],
    )


def build_main_chapters(doc: Document) -> None:
    """Section 3: Chapters 1–5, References, and Appendices A–H (Arabic 1, 2, 3...)."""
    sec = doc.add_section(WD_SECTION.NEW_PAGE)
    apply_a4_margins(sec)
    configure_page_number_footer(sec, num_fmt="decimal", start_at=1)

    # =========================================================================
    # CHAPTER 1: INTRODUCTION
    # =========================================================================
    add_chapter_heading(doc, "CHAPTER 1: INTRODUCTION", page_break=False)

    add_section_heading(doc, "1.1 Background")
    add_body(
        doc,
        "Rapid urbanization across Tanzania has steadily intensified demand for accessible, "
        "transparent, and affordable rental accommodation. According to the 2022 Tanzania "
        "Population and Housing Census conducted by the National Bureau of Statistics (NBS) and "
        "the Office of the Chief Government Statistician (OCGS), the national population reached "
        "61.74 million with an annual growth rate of 3.2 percent, while the urban population share "
        "rose from 29.6 percent in 2012 to 37.4 percent in 2022 [1]. Dar es Salaam alone accounts "
        "for 5.38 million residents, where homeownership stands at just 40.4 percent, making private "
        "rental housing the primary tenure mode for students, young professionals, and migrating "
        "families [1].",
    )
    add_body(
        doc,
        "Concurrently, digital connectivity in Tanzania has expanded rapidly. The Tanzania "
        "Communications Regulatory Authority (TCRA) reported 58.1 million internet subscriptions "
        "(85.3 percent penetration) and 28.5 million active smartphones (41.82 percent smartphone "
        "penetration) by the quarter ending December 2025, with over 99 percent of internet access "
        "occurring via mobile networks [2]. Mobile money ecosystems such as M-Pesa, Airtel Money, "
        "Mixx by Yas, HaloPesa, and AzamPesa have normalized digital payments across everyday "
        "urban commerce.",
    )
    add_body(
        doc,
        "Despite high mobile penetration, Tanzania's urban rental supply remains predominantly "
        "informal. World Bank research in Dar es Salaam confirms that rental housing operates "
        "largely through small-scale, self-builder landlords who construct incremental rooming "
        "units (nyumba za kupanga) and rely on informal neighborhood networks rather than formal "
        "property portals [3], [4]. Empirical studies by the Centre for Affordable Housing Finance "
        "in Africa (CAHF) further show that tenants typically depend on informal local brokers "
        "(madalali) operating within ward and sub-ward (Mtaa) boundaries to discover vacant rooms "
        "[5]. Once a room is secured, tenants must separately visit scattered carpentry workshops "
        "and retail outlets to acquire furniture and assess whether items fit modest room "
        "dimensions. Bridging this gap requires a localized, mobile-first geospatial platform that "
        "unifies verified housing discovery, transparent brokerage, and spatial furnishing.",
    )

    add_section_heading(doc, "1.2 Statement of the Problem")
    add_body(
        doc,
        "Prospective tenants in Tanzanian cities experience high search friction, information "
        "asymmetry, and financial risk when locating rental rooms and furnishing them. Because "
        "most listings circulate through informal madalali or unstructured social media groups, "
        "tenants encounter unverified addresses, inconsistent pricing, non-refundable viewing "
        "fees, and duplicate listings lacking owner consent [5], [6]. Research on real estate "
        "agency formalization in Tanzania highlights that weak digital verification and fragmented "
        "regulation undermine trust between landlords, brokers, and renters [6]. Furthermore, "
        "spatial proximity to roads, transit corridors, and universities strongly determines rental "
        "value in Dar es Salaam [7], yet existing local classified websites rely on coarse text "
        "filters rather than interactive map coordinates or Tanzanian Region–District–Mtaa "
        "hierarchies. After leasing a room, tenants still lack accessible tools to discover nearby "
        "furniture shops or visualize how furniture fits their actual space before purchase. "
        "Without a unified, verified geospatial platform tailored to Tanzanian workflows and mobile "
        "devices, tenants waste time and money while legitimate landlords, authorized brokers, and "
        "local furniture shops lose market reach.",
    )

    add_section_heading(doc, "1.3 Objectives")
    add_subsection_heading(doc, "1.3.1 Main Objective")
    add_body(
        doc,
        "To design and develop ROOMIFY, a cross-platform geospatial housing and furnishing "
        "marketplace that streamlines verified rental discovery, booking, and room visualization "
        "for urban users in Tanzania.",
    )

    add_subsection_heading(doc, "1.3.2 Specific Objectives")
    for label, text in [
        ("1. SO1: ", "To elicit and specify functional, non-functional, and regulatory requirements for verified geospatial rental discovery, brokerage, and furnishing workflows in urban Tanzania."),
        ("2. SO2: ", "To design a cross-platform client-server architecture, relational database schema, and bilingual responsive user interface supporting tenants, landlords, brokers, shop owners, and administrators."),
        ("3. SO3: ", "To implement ROOMIFY backend services, interactive map discovery, mobile money booking workflows, real-time messaging, and generative artificial intelligence room arrangement modules."),
        ("4. SO4: ", "To verify and evaluate the integrated ROOMIFY system against functional correctness, security, cross-device usability, and performance requirements."),
    ]:
        add_numbered(doc, label, text)

    add_section_heading(doc, "1.4 Project Questions")
    for label, text in [
        ("1. PQ1: ", "What functional, usability, and regulatory requirements govern transparent digital rental discovery and furnishing transactions in urban Tanzania?"),
        ("2. PQ2: ", "How can a cross-platform architecture and relational schema securely support multi-role housing, brokerage, and furnishing workflows?"),
        ("3. PQ3: ", "How can geospatial filtering, real-time messaging, mobile money checkout, and generative room visualization be integrated across mobile and web clients?"),
        ("4. PQ4: ", "To what extent does the implemented ROOMIFY system satisfy defined functional accuracy, security, performance, and user acceptance criteria?"),
    ]:
        add_numbered(doc, label, text)

    add_section_heading(doc, "1.5 Significance of the Project")
    add_body(
        doc,
        "ROOMIFY delivers practical value across multiple stakeholder groups in Tanzania's urban "
        "housing ecosystem. For tenants and university students, interactive map search, verified "
        "owner-authorized badges, transparent viewing-fee disclosure, and generative interior "
        "visualization reduce search costs, fraud exposure, and furnishing guesswork. For "
        "self-builder landlords and verified madalali, structured four-step multi-unit property "
        "listing, digital viewing requests, and booking management streamline occupancy tracking. "
        "For local furniture shops, geo-tagged product catalogues link room discovery directly to "
        "nearby furnishing suppliers. Academically, the project demonstrates an applied Kotlin "
        "Multiplatform and Spring Boot architecture integrating geospatial analytics, real-time "
        "WebSocket messaging, and generative artificial intelligence under Tanzanian data "
        "protection standards.",
    )

    add_section_heading(doc, "1.6 Scope of the Project")
    add_body(
        doc,
        "This project covers the end-to-end analysis, architectural design, implementation, and "
        "evaluation of ROOMIFY across Android and Web clients backed by a cloud-hosted Spring Boot "
        "service and PostgreSQL database. Functional coverage includes role-based registration and "
        "verification (TENANT, OWNER, DALALI, ADMIN), bilingual English and Swahili interfaces, "
        "interactive map discovery with Region–District–Mtaa filtering, four-step property posting "
        "for single rooms and multi-unit buildings, viewing requests, sandboxed mobile money "
        "booking workflows, real-time chat, geo-located furniture shop catalogues, and generative "
        "AI room arrangement visualization.",
    )
    add_body(
        doc,
        "The project explicitly excludes automated legal lease enforcement, live government "
        "National Identification Authority (NIDA) biometric API verification (which requires "
        "commercial licensing), production settlement with commercial mobile money Payment Service "
        "Providers (PSPs), and physical furniture logistics or delivery tracking.",
    )

    add_section_heading(doc, "1.7 Limitations")
    add_body(
        doc,
        "Three practical constraints bound this study. First, live mobile money gateway "
        "disbursements and automated NIDA identity checks require institutional licensing beyond "
        "an undergraduate timeline; therefore, ROOMIFY implements modular verification workflows "
        "and sandboxed payment tracking ready for future PSP webhooks. Second, generative room "
        "visualization depends on third-party Google Gemini API availability and image upload "
        "bandwidth on mobile networks. Third, field validation focuses primarily on Dar es Salaam "
        "urban respondents, which may not fully capture rural rental dynamics.",
    )

    add_section_heading(doc, "1.8 Organization of the Report")
    add_body(
        doc,
        "The remainder of this mid-semester report is structured into four chapters. Chapter 2 "
        "reviews conceptual foundations, theoretical frameworks, and related housing and spatial "
        "software systems to establish the research gap. Chapter 3 details the research approach, "
        "requirements elicitation, Agile development methodology, system requirements, technology "
        "stack, feasibility, and ethical safeguards. Chapter 4 presents the proposed system "
        "architecture, Unified Modeling Language (UML) models, database design, and responsive "
        "interface wireframes. Chapter 5 concludes the mid-semester progress, reviews objective "
        "achievement, and outlines recommendations and second-semester work.",
    )

    # =========================================================================
    # CHAPTER 2: LITERATURE REVIEW
    # =========================================================================
    add_chapter_heading(doc, "CHAPTER 2: LITERATURE REVIEW", page_break=True)

    add_section_heading(doc, "2.1 Introduction")
    add_body(
        doc,
        "This chapter examines the conceptual, theoretical, and empirical literature underpinning "
        "digital rental marketplaces, geospatial real estate software, cross-platform application "
        "engineering, and generative interior visualization. It critically evaluates existing "
        "international and local systems, conducts a structured feature comparison, isolates the "
        "specific problem gap in the Tanzanian urban context, and justifies the architectural "
        "choices of ROOMIFY.",
    )

    add_section_heading(doc, "2.2 Conceptual Review")
    add_body(
        doc,
        "Modern property technology (PropTech) platforms converge four core computing domains: "
        "geospatial discovery, cross-platform client engineering, generative interior "
        "visualization, and stateless API security.",
    )
    add_body(
        doc,
        "Geospatial real estate systems replace ambiguous textual addresses with "
        "latitude–longitude coordinates, spatial clustering, and proximity analytics. In urban "
        "housing markets such as Dar es Salaam, Nyanda demonstrated that spatial dependence and "
        "proximity to primary roads and central business hubs exert statistically significant "
        "effects on rental and property prices [7]. Complementing this econometric evidence, "
        "Aydinoglu et al. showed that mobile applications combining Geographic Information System "
        "(GIS) layers with interactive map markers enable accurate, location-aware real estate "
        "evaluation within smart cities [8].",
    )
    add_body(
        doc,
        "Delivering consistent user experiences across heterogeneous consumer smartphones and "
        "desktop browsers poses a major engineering challenge for resource-constrained teams. "
        "Kotlin Multiplatform (KMP) and Compose Multiplatform address this challenge by enabling "
        "shared business logic, networking, serialization, and declarative user interfaces across "
        "Android, WebAssembly (Wasm), and Desktop targets from a single codebase. Empirical "
        "studies by Stojkov et al. confirm that KMP achieves high code-sharing ratios while "
        "preserving native platform interoperability for hardware-dependent features such as maps "
        "and sensors [9]. Recent benchmarking by Afina et al. further demonstrates that Kotlin "
        "Multiplatform achieves competitive rendering responsiveness and predictable state "
        "transitions when paired with unidirectional state management architectures [10].",
    )
    add_body(
        doc,
        "Beyond property search, prospective renters struggle to judge whether furniture fits "
        "compact rooms. Recent advances in generative artificial intelligence (AI) enable rapid "
        "interior visualization directly from room photographs. Wang et al. introduced "
        "RoomDreaming, showing through user studies at ACM CHI that generative AI significantly "
        "lowers the cognitive barrier for non-expert users exploring iterative interior layouts "
        "[11]. Similarly, Chen et al. demonstrated that modern generative image models balance "
        "aesthetic plausibility and spatial efficiency when conditioned on room geometry and "
        "furnishing prompts [12].",
    )
    add_body(
        doc,
        "Finally, multi-role marketplaces require strict authentication and authorization "
        "boundaries. Nugraha et al. analyzed JSON Web Tokens (JWT) in RESTful architectures, "
        "confirming that short-lived, cryptographically signed stateless tokens provide "
        "low-latency authentication suitable for distributed mobile clients when transmitted over "
        "HTTPS with rigorous signature verification [13]. Nasab et al. similarly catalogued "
        "industry security practices for service-oriented backends, emphasizing Role-Based Access "
        "Control (RBAC), input validation, and audit logging as essential defences against "
        "privilege escalation [14].",
    )

    add_section_heading(doc, "2.3 Theoretical Review")
    add_body(
        doc,
        "Three foundational frameworks guide the engineering and evaluation of ROOMIFY. First, "
        "Spatial Hedonic and Proximity Theory, empirically validated for Dar es Salaam by Nyanda "
        "[7], posits that housing utility is jointly determined by structural attributes (room "
        "category, amenities, dimensions) and spatial accessibility (distance from paved roads, "
        "proximity to transit and workplaces). ROOMIFY operationalizes this theory directly "
        "through coordinate-based map discovery, distance_from_road attributes, and Tanzanian "
        "administrative hierarchy filters.",
    )
    add_body(
        doc,
        "Second, Representational State Transfer (REST) Architecture, formally standardized in "
        "IETF RFC 9110 [15], establishes stateless client-server communication, uniform resource "
        "identifiers, and standard HTTP semantics. Pairing RESTful endpoints with stateless JWT "
        "authentication [13] and WebSocket channels allows ROOMIFY to scale independently across "
        "mobile and web clients while supporting real-time chat.",
    )
    add_body(
        doc,
        "Third, the ISO/IEC 25010:2023 Software Product Quality Model [16] defines measurable "
        "product quality characteristics—including functional suitability, performance efficiency, "
        "compatibility, interaction capability, reliability, and security. This model governs the "
        "non-functional requirements in Chapter 3 and provides the benchmark criteria for system "
        "testing and user evaluation in the second semester.",
    )

    add_section_heading(doc, "2.4 Review of Related Works")
    add_body(
        doc,
        "Several academic and commercial platforms have attempted to digitize rental discovery, "
        "geospatial valuation, or interior space visualization. Table 2.1 summarizes "
        "representative peer-reviewed and regional systems relevant to ROOMIFY, highlighting their "
        "contributions and practical limitations in the Tanzanian urban context.",
    )

    add_styled_table(
        doc,
        caption="Table 2.1: Summary of Related Digital Housing, Geospatial, and Interior AI Systems",
        headers=["Reference / System", "Platform & Core Tech", "Key Capabilities", "Limitations for Tanzania"],
        rows=[
            [
                "Cholaraja et al. (2024) — Justrent [17]",
                "Web application (HTML/CSS/JS, relational backend)",
                "Online house listings, search filters, tenant–owner booking requests",
                "Text-only search without interactive GIS map clustering; no mobile client, no broker verification, no Swahili or mobile money support.",
            ],
            [
                "Diaz et al. (2024) — RoomMeet [18]",
                "Android mobile application",
                "Roommate and boarding room matching, in-app messaging, profile browsing",
                "Android-only; lacks multi-unit landlord inventory, formal broker authorization, furniture marketplace, and AI room visualization.",
            ],
            [
                "Monteverde et al. (2023) — Smart Finder [19]",
                "Web app developed via Rapid Application Development",
                "Geolocation-assisted rental search evaluated against ISO/IEC 25010 usability criteria",
                "Single-platform web design; does not address informal brokerage fraud, local administrative hierarchies, or post-lease furnishing.",
            ],
            [
                "Aydinoglu et al. (2024) — Geo-Analytic RE App [8]",
                "Mobile GIS app with spatial valuation overlays",
                "High-precision map analytics, proximity queries, automated property valuation",
                "Tailored to formal European cadastral registries; lacks tenant–owner chat, booking, and informal rental workflows.",
            ],
            [
                "Wang et al. (2024) — RoomDreaming [11]",
                "Generative AI interior design prototype",
                "Iterative AI-generated room furnishing and style exploration from user inputs",
                "Standalone design tool; completely decoupled from live rental listings, local furniture shop inventory, and marketplace pricing.",
            ],
            [
                "Local Classifieds & Informal Madalali [5], [6]",
                "Classified websites, WhatsApp groups, street brokers",
                "High local inventory reach within Dar es Salaam Mitaa and Swahili familiarity",
                "Duplicate listings, unverified viewing fees, absent map pins, zero owner-authorization audit trails, and fragmented furnishing search.",
            ],
        ],
        col_widths_cm=[3.4, 3.2, 4.2, 5.0],
    )

    add_body(
        doc,
        "As Table 2.1 illustrates, existing academic rental systems such as Justrent [17], "
        "RoomMeet [18], and the Rental House Smart Finder [19] digitize basic search and booking "
        "workflows but remain constrained to single platforms and formal Western or Asian rental "
        "assumptions. Conversely, GIS-focused applications such as Aydinoglu et al. [8] offer "
        "strong spatial tooling without transactional rental or brokerage workflows, while "
        "generative interior systems such as RoomDreaming [11] operate in isolation from real "
        "property listings and local furniture vendors. Meanwhile, informal Tanzanian madalali "
        "and social media listings provide local neighborhood reach but fail to deliver spatial "
        "transparency, broker accountability, or verified owner consent [5], [6].",
    )

    add_section_heading(doc, "2.5 Comparative Analysis")
    add_body(
        doc,
        "To pinpoint exact functional gaps across surveyed solutions, Table 2.2 compares "
        "representative existing systems against ROOMIFY across eight domain-critical criteria "
        "derived from Tanzanian urban rental requirements.",
    )

    add_styled_table(
        doc,
        caption="Table 2.2: Feature Comparison of Existing Rental Solutions and ROOMIFY",
        headers=["Evaluation Criterion", "Justrent [17]", "RoomMeet [18]", "Smart Finder [19]", "Geo-Analytic [8]", "Local Dalali [5]", "ROOMIFY"],
        rows=[
            ["Cross-Platform (Android + Web)", "No", "No", "No", "No", "Partial", "Yes (KMP)"],
            ["Interactive Map & Clustering", "No", "Partial", "Partial", "Yes", "No", "Yes"],
            ["Region–District–Mtaa Hierarchy", "No", "No", "No", "No", "Partial", "Yes"],
            ["Owner-Authorized Broker Flow", "No", "No", "No", "No", "No", "Yes"],
            ["Mobile Money Booking Tracking", "No", "No", "No", "No", "Informal", "Yes"],
            ["Real-Time WebSocket Chat", "No", "Yes", "No", "No", "External", "Yes"],
            ["Geo-Tagged Furniture Shops Map", "No", "No", "No", "No", "No", "Yes"],
            ["Generative AI Room Layout", "No", "No", "No", "No", "No", "Yes (Gemini)"],
        ],
        col_widths_cm=[4.8, 1.7, 1.8, 1.8, 1.8, 1.8, 2.1],
    )

    add_body(
        doc,
        "Table 2.2 reveals that no single existing solution combines cross-platform mobile and web "
        "accessibility with Tanzanian geospatial hierarchies, verifiable owner-authorized "
        "brokerage, real-time messaging, local furnishing discovery, and generative interior "
        "visualization. Existing platforms address at most two or three of these dimensions in "
        "isolation.",
    )

    add_section_heading(doc, "2.6 Knowledge and Project Gap")
    add_body(
        doc,
        "Synthesizing the reviewed literature exposes a clear socio-technical gap in East African "
        "PropTech. First, academic rental platforms neglect the socio-economic realities of "
        "Tanzanian self-builder rental markets—specifically multi-unit rooming compounds, "
        "transparent viewing-fee disclosure, and accountable owner-authorized madalali [4]–[6]. "
        "Second, no localized platform bridges the post-discovery journey by connecting geo-tagged "
        "rental rooms with nearby furniture vendors and generative AI spatial visualization on "
        "mobile devices. Third, maintaining separate Android and Web codebases is costly for "
        "emerging-market startups, yet few applied housing systems leverage Kotlin Multiplatform "
        "to deliver native-grade mobile usability alongside responsive browser access.",
    )

    add_section_heading(doc, "2.7 Proposed Solution")
    add_body(
        doc,
        "ROOMIFY closes these gaps by unifying verified geospatial housing discovery, accountable "
        "brokerage, local furniture commerce, and AI-assisted room visualization within a single "
        "cross-platform ecosystem. Built with Kotlin Multiplatform and Compose Multiplatform on "
        "the frontend and Spring Boot with PostgreSQL on the backend, ROOMIFY provides interactive "
        "Google Maps discovery with Region–District–Mtaa filtering, a structured four-step "
        "multi-unit property posting wizard, explicit owner-authorization flags for brokers, "
        "bilingual English–Swahili support, WebSocket chat, mobile money booking workflows, "
        "geo-located furniture shop listings, and Google Gemini room arrangement previews.",
    )

    # =========================================================================
    # CHAPTER 3: METHODOLOGY
    # =========================================================================
    add_chapter_heading(doc, "CHAPTER 3: METHODOLOGY", page_break=True)

    add_section_heading(doc, "3.1 Introduction")
    add_body(
        doc,
        "This chapter presents the research and engineering methodology adopted to execute the "
        "ROOMIFY project. It outlines the phased project design, requirements gathering "
        "procedures, Agile software development process, traceable functional and non-functional "
        "requirements, technology stack, feasibility assessment, and data protection safeguards "
        "aligned with Tanzanian law.",
    )

    add_section_heading(doc, "3.2 Project Design and Approach")
    add_body(
        doc,
        "The project follows a five-stage design-science and software engineering pipeline linking "
        "user needs directly to system verification. Figure 3.1 illustrates the sequential flow "
        "and iterative feedback loops connecting requirements elicitation, architectural design, "
        "cross-platform implementation, verification testing, and evaluation.",
    )

    add_figure_block(
        doc,
        fig_id="fig_3_1",
        caption="Figure 3.1: Iterative Project Design and Execution Pipeline",
        description="5-stage flowchart: Requirements Elicitation -> System Analysis & Design -> "
                    "Iterative Implementation (Spring Boot + KMP) -> Verification & Testing -> "
                    "Evaluation & Deployment, with defect/refinement feedback loops.",
    )

    add_body(
        doc,
        "As shown in Figure 3.1, each stage produces concrete deliverables that feed directly into "
        "the next milestone while permitting controlled backward refinement when usability or "
        "architectural defects emerge. Stages 1 and 2 and core foundational sprints of Stage 3 "
        "represent the mid-semester scope, whereas comprehensive Stage 4 verification and Stage 5 "
        "user acceptance evaluation form the primary second-semester milestones.",
    )

    add_section_heading(doc, "3.3 Requirements Gathering and Data Collection")
    add_body(
        doc,
        "Requirements were gathered using a triangulated mixed-methods strategy combining "
        "documentary analysis, competitive system review, and primary stakeholder engagement in "
        "Dar es Salaam. First, documentary analysis of NBS census housing reports, TCRA "
        "connectivity statistics, CAHF rental studies, and the Tanzania Personal Data Protection "
        "Act (2022) established macro-level domain constraints and compliance rules. Second, "
        "inspection of existing rental websites and informal brokerage channels surfaced recurring "
        "pain points such as unverified viewing fees, duplicate broker posts, and missing "
        "coordinate pins.",
    )
    add_body(
        doc,
        "Third, structured questionnaires (Appendix A) and semi-structured interviews (Appendix B) "
        "were designed for purposively sampled urban stakeholders across Kinondoni, Ubungo, and "
        "Ilala districts—specifically university students and young professionals (tenants), "
        "self-builder property owners, local madalali, and furniture shop operators. [Insert "
        "verified field sample counts, e.g., n = XX questionnaire respondents and YY interviewees, "
        "after primary data tabulation.] Collected responses were synthesized into prioritized "
        "user stories and mapped directly onto Specific Objectives SO1–SO4 to preserve end-to-end "
        "traceability.",
    )

    add_section_heading(doc, "3.4 Software Development Methodology")
    add_body(
        doc,
        "ROOMIFY is developed using an Iterative and Incremental Agile (Scrum-inspired) "
        "methodology organized into two-week sprints, reflecting empirical evidence from "
        "Monteverde et al. that iterative rapid prototyping improves ISO/IEC 25010 usability "
        "alignment in rental applications [19]. Compared with a rigid Waterfall model, Agile "
        "allows early testing of geospatial map ergonomics on small-screen smartphones, rapid "
        "refinement of bilingual Swahili–English copy, and incremental integration of external "
        "services such as Google Maps, Firebase Cloud Messaging (FCM), and Google Gemini.",
    )
    add_body(
        doc,
        "Each sprint follows a four-step cadence: (1) backlog prioritization linked to "
        "requirements FR01–FR12, (2) parallel backend endpoint and KMP UI screen implementation, "
        "(3) automated backend tests and manual mobile/web viewport checks, and (4) supervisor "
        "review and backlog adjustment. Version control is managed via Git with modular separation "
        "between backend, frontend, and database repositories.",
    )

    add_section_heading(doc, "3.5 System Requirements")
    add_subsection_heading(doc, "3.5.1 Functional Requirements")
    add_body(
        doc,
        "Table 3.1 specifies twelve core functional requirements that ROOMIFY implements, each "
        "explicitly linked to a Specific Objective (SO1–SO4) to uphold the golden thread of "
        "traceability.",
    )

    add_styled_table(
        doc,
        caption="Table 3.1: Functional Requirements Linked to Specific Objectives",
        headers=["Req. ID", "Requirement Description", "Actor(s)", "Objective"],
        rows=[
            ["FR01", "Register, authenticate, and manage role-based accounts (TENANT, OWNER, DALALI, ADMIN) using stateless JWT and Google OAuth.", "All Users", "SO1, SO3"],
            ["FR02", "Switch interface language dynamically between English and Swahili across navigation, forms, and map filters.", "All Users", "SO2, SO3"],
            ["FR03", "Discover rental rooms and multi-unit properties on an interactive clustered map with price, category, amenity, and Region–District–Mtaa filters.", "Tenant, Guest", "SO2, SO3"],
            ["FR04", "Create and publish single-room or multi-unit building listings via a four-step wizard capturing coordinates, photos, amenities, rules, and viewing fees.", "Owner, Dalali", "SO2, SO3"],
            ["FR05", "Verify broker (Dalali) identities via NIDA/license records and enforce owner-authorization badges on broker-managed listings.", "Admin, Owner, Dalali", "SO1, SO3"],
            ["FR06", "Submit viewing requests and room bookings with date scheduling, status transitions (PENDING, CONFIRMED, CANCELLED), and fee breakdown.", "Tenant, Owner, Dalali", "SO3, SO4"],
            ["FR07", "Record and track mobile money payment intents across Tanzanian networks (M-Pesa, Airtel Money, Mixx by Yas, HaloPesa, AzamPesa).", "Tenant, Owner", "SO3, SO4"],
            ["FR08", "Exchange real-time text messages between tenants, owners, brokers, and shop vendors over WebSockets with push notification alerts.", "Tenant, Owner, Dalali", "SO3, SO4"],
            ["FR09", "Publish, browse, and geo-locate local furniture shops and individual furniture items on an interactive marketplace map.", "Vendor, Tenant", "SO2, SO3"],
            ["FR10", "Generate AI-assisted room furnishing visualizations from uploaded room photos, selected furniture items, styles, and room dimensions via Google Gemini.", "Tenant, Owner", "SO3, SO4"],
            ["FR11", "Save favourite listings, submit ratings and reviews, and receive in-app and FCM push notifications for booking updates.", "Tenant, Owner", "SO3, SO4"],
            ["FR12", "Monitor platform analytics, approve or reject pending user/broker verifications, and review system audit logs via an administrative dashboard.", "Admin", "SO2, SO4"],
        ],
        col_widths_cm=[1.7, 9.6, 2.5, 2.0],
    )

    add_body(
        doc,
        "As Table 3.1 shows, every core capability—from geospatial filtering (FR03) and broker "
        "verification (FR05) to furniture discovery (FR09) and generative room arrangement "
        "(FR10)—traces directly to the project objectives and informs the architectural models in "
        "Chapter 4.",
    )

    add_subsection_heading(doc, "3.5.2 Non-Functional Requirements")
    add_body(
        doc,
        "Table 3.2 defines six measurable non-functional requirements aligned with ISO/IEC "
        "25010:2023 quality attributes [16].",
    )

    add_styled_table(
        doc,
        caption="Table 3.2: Non-Functional Requirements and Measurable Quality Targets",
        headers=["Req. ID", "ISO/IEC 25010 Attribute", "Measurable Quality Requirement", "Verification Target"],
        rows=[
            ["NFR01", "Performance Efficiency", "REST API read queries for filtered map rooms shall respond within 500 ms under standard 4G connectivity (<= 50 concurrent users).", "JMeter / Ktor timing logs (p95 <= 500 ms)"],
            ["NFR02", "Security", "Passwords shall be salted and hashed with BCrypt; all client-server traffic shall enforce HTTPS/TLS, stateless JWT expiry, and server-side RBAC.", "Spring Security & JWT negative tests"],
            ["NFR03", "Interaction Capability", "Responsive UI shall render cleanly without horizontal clipping or obscured controls across 360 dp phones, tablets, and desktop viewports.", "Cross-device viewport audit & UAT (SUS >= 75)"],
            ["NFR04", "Compatibility", "Shared KMP client shall run natively on Android API 24–36 and modern WebAssembly-enabled mobile and desktop browsers.", "Multi-target build & browser matrix check"],
            ["NFR05", "Reliability", "Cloud-hosted backend on Fly.io shall maintain >= 99% uptime during evaluation and degrade AI visualization gracefully via fallback models.", "Health-check monitoring & fault-injection tests"],
            ["NFR06", "Maintainability", "Frontend and backend modules shall separate UI, DTOs, services, and repositories with >= 80% shared business logic across KMP targets.", "Static analysis & module dependency review"],
        ],
        col_widths_cm=[1.7, 3.0, 7.3, 3.8],
    )

    add_body(
        doc,
        "Table 3.2 provides objective acceptance thresholds that prevent subjective quality claims "
        "and directly drive the verification test plan in Appendix F.",
    )

    add_subsection_heading(doc, "3.5.3 User Requirements")
    add_body(
        doc,
        "Stakeholders require low-friction workflows tailored to daily mobile use. Tenants require "
        "instant visual location confirmation relative to roads and landmarks, upfront visibility "
        "of rent and viewing fees, one-tap Swahili language toggling, and direct chat without "
        "sharing private phone numbers prematurely. Landlords and madalali require a clear "
        "step-by-step listing flow with smartphone camera upload and centralized booking status "
        "control. Administrators require an actionable queue to approve verified brokers and "
        "inspect audit trails.",
    )

    add_subsection_heading(doc, "3.5.4 System Requirements")
    add_body(
        doc,
        "On the client side, Android users require a smartphone running Android 7.0 (API 24) or "
        "higher with at least 2 GB RAM, GPS location services, and internet access; web users "
        "require any modern evergreen browser supporting WebAssembly and JavaScript. On the server "
        "side, the production backend requires a Linux container environment with Java 21 Runtime, "
        "minimum 1 GB RAM, 1 vCPU (provisioned via Fly.io), a managed PostgreSQL 17.5 relational "
        "database, HTTPS TLS termination, and API credentials for Google Maps, Firebase Cloud "
        "Messaging, and Google Gemini.",
    )

    add_section_heading(doc, "3.6 Tools and Technologies")
    add_body(
        doc,
        "Technology selection prioritized single-codebase cross-platform efficiency [9], [10], "
        "enterprise-grade security, and free or low-cost cloud deployment suitable for an "
        "undergraduate FYP. Table 3.3 details the finalized technology stack.",
    )

    add_styled_table(
        doc,
        caption="Table 3.3: Development Tools, Frameworks, and Deployment Stack",
        headers=["Layer / Domain", "Selected Technology", "Version", "Rationale"],
        rows=[
            ["Cross-Platform Client", "Kotlin Multiplatform & Compose Multiplatform (Material 3)", "Kotlin 2.4.10, Compose 1.11.1", "Shares UI, state, and networking across Android (API 24–36) and Web (Wasm/JS) from one codebase [9], [10]."],
            ["Networking & Media", "Ktor Client, Kotlinx Serialization, Kamel, Calf Picker", "Ktor 3.2.3, Serialization 1.11.0", "Coroutine-native HTTP client, type-safe JSON parsing, async image caching, and cross-platform uploads."],
            ["Mapping & Geospatial", "Google Maps Compose (Android), Google Maps JS + MarkerClusterer (Web)", "Maps Compose 4.4.1, Play Services 19.0.0", "High-detail Tanzanian street, ward, and Mtaa coverage with smooth clustered pin exploration."],
            ["Backend Framework", "Spring Boot (Web, Security, Data JPA, WebSocket, Mail)", "Spring Boot 3.5.13, Java 21", "Mature enterprise architecture with rapid REST/STOMP WebSocket development and strong RBAC support."],
            ["Auth & Push Alerts", "JJWT (Stateless JWT), Google OAuth, Firebase Admin SDK", "JJWT 0.12.6, Firebase 9.2.0", "Secure stateless token validation and reliable cross-device push notifications via FCM."],
            ["Database", "PostgreSQL (with H2 for automated tests)", "PostgreSQL 17.5", "Robust ACID relational integrity, coordinate indexing, and clean JPA migration support."],
            ["Generative AI", "Google Gemini REST API (OkHttp 4.12.0 in AIService)", "Gemini Image/Text Models", "Generates photorealistic furnished room previews with automated model fallback and image downscaling."],
            ["Cloud Deployment", "Fly.io (Dockerized Backend), Vercel (Wasm Web App), Git", "Docker / Fly CLI", "Automated HTTPS, zero-downtime container hosting, and fast global CDN delivery for the web client."],
        ],
        col_widths_cm=[3.0, 4.4, 2.8, 5.6],
    )

    add_body(
        doc,
        "As summarized in Table 3.3, every tool was selected for direct technical synergy and "
        "verified compatibility inside the project's Gradle and Maven build pipelines.",
    )

    add_section_heading(doc, "3.7 Feasibility Analysis")
    add_body(
        doc,
        "A five-dimensional feasibility assessment confirmed the viability of ROOMIFY within "
        "undergraduate time and resource constraints. Technical feasibility is high because the "
        "team possesses proficiency in Kotlin, Java, Spring Boot, SQL, and REST APIs, and core "
        "cross-platform modules are already operational in prototype form. Operational feasibility "
        "is strong because bilingual English–Swahili menus, intuitive map pins, and familiar "
        "mobile money options align closely with existing Tanzanian smartphone habits [2]. "
        "Economic feasibility is favorable: development relies entirely on open-source frameworks "
        "and free or student-tier cloud quotas (Fly.io, Vercel, Firebase, and Gemini developer "
        "tiers), keeping direct project expenditure minimal (Appendix G). Schedule feasibility is "
        "secured through disciplined two-week Agile sprints spanning Semesters 1 and 2. Legal "
        "feasibility is maintained by avoiding unauthorized automated NIDA scraping and aligning "
        "all personal data flows with Tanzanian statutory requirements.",
    )

    add_section_heading(doc, "3.8 Ethical and Data Protection Considerations")
    add_body(
        doc,
        "ROOMIFY handles sensitive personal information including full names, phone numbers, email "
        "addresses, residential coordinates, and optional broker identification records. System "
        "design therefore adheres to the United Republic of Tanzania Personal Data Protection Act, "
        "2022 (Act No. 11 of 2022) [20], enforcing lawful purpose limitation, data minimization, "
        "and explicit user consent during registration and field surveys (Appendix C). Sensitive "
        "credentials are encrypted using BCrypt hashing and HTTPS transport, administrative "
        "actions are logged in audit_logs, and users retain control over listing visibility and "
        "notification preferences. Field survey and interview participation is strictly voluntary, "
        "anonymized prior to analysis, and free from deceptive incentives.",
    )

    # =========================================================================
    # CHAPTER 4: SYSTEM ANALYSIS AND DESIGN
    # =========================================================================
    add_chapter_heading(doc, "CHAPTER 4: SYSTEM ANALYSIS AND DESIGN", page_break=True)

    add_section_heading(doc, "4.1 Introduction")
    add_body(
        doc,
        "This chapter translates the validated requirements from Chapter 3 into formal "
        "architectural, behavioral, data, and interface specifications for ROOMIFY. It details the "
        "proposed system modules, multi-tier architecture, use case models, UML interaction and "
        "activity workflows, relational database schema, and responsive multi-viewport interface "
        "design.",
    )

    add_section_heading(doc, "4.2 Proposed System")
    add_body(
        doc,
        "ROOMIFY operates as an integrated, role-aware platform serving five user groups: Tenants "
        "(and unauthenticated Guests), Property Owners (Landlords), Verified Brokers (Madalali), "
        "Furniture Shop Owners, and System Administrators. Unauthenticated guests can explore "
        "clustered map pins, toggle between English and Swahili, and inspect public property or "
        "furniture details without friction. Authenticated tenants unlock personalized map "
        "preference filtering, favourite lists, viewing and room booking requests, mobile money "
        "payment tracking, real-time WebSocket chat, and generative AI room arrangement previews.",
    )
    add_body(
        doc,
        "Property owners manage individual rooms or entire multi-unit residential buildings "
        "through a four-step listing wizard, authorize trusted madalali to market specific units, "
        "and manage incoming bookings via a dedicated owner dashboard. Madalali submit "
        "identification documents for administrative verification and receive transparent "
        "authorization badges on owner-approved listings. Furniture vendors pin shop locations on "
        "the marketplace map and link catalogue items directly into tenant room-planning "
        "workflows, while administrators oversee verification queues, platform analytics, and "
        "security audit logs.",
    )

    add_section_heading(doc, "4.3 System Architecture")
    add_body(
        doc,
        "ROOMIFY employs a three-tier, stateless client-server architecture combining RESTful "
        "HTTP/JSON APIs [15], STOMP-over-WebSocket real-time channels, and external cloud "
        "integrations. Figure 4.1 depicts the logical architecture, component boundaries, "
        "communication protocols, and data flows across all layers.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_1",
        caption="Figure 4.1: ROOMIFY Multi-Tier Cross-Platform System Architecture",
        description="3-tier diagram showing Android & Wasm Web KMP Clients -> Spring Security JWT "
                    "Filter, 19 REST Controllers + STOMP WebSocket, Domain Services, JPA Repos -> "
                    "PostgreSQL 17.5, Google Gemini API, Firebase Cloud Messaging, Google Maps.",
    )

    add_body(
        doc,
        "Figure 4.1 highlights two deliberate architectural strengths. First, centralizing "
        "authentication, RBAC, and validation inside the Spring Security JWT filter guarantees "
        "uniform security enforcement regardless of whether requests originate from Android or Web "
        "clients, aligning with service security best practices [14]. Second, isolating "
        "third-party integrations (AIService, NotificationService, MediaStorageService) behind "
        "domain service interfaces decouples core rental workflows from external vendor latency or "
        "future mobile money PSP upgrades.",
    )

    add_section_heading(doc, "4.4 Use Case Analysis")
    add_body(
        doc,
        "To define system boundaries and actor responsibilities clearly, Figure 4.2 models the "
        "primary interactions between ROOMIFY's five user roles and core platform capabilities.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_2",
        caption="Figure 4.2: ROOMIFY System Use Case Diagram",
        description="UML Use Case Diagram depicting Actors (Tenant/Guest, Property Owner, Dalali, "
                    "Furniture Vendor, Administrator) interacting with UC1–UC9 inside ROOMIFY.",
    )

    add_body(
        doc,
        "Figure 4.2 demonstrates clean separation of duties across marketplace roles while showing "
        "shared communication channels (UC1, UC4). Table 4.1 expands the six highest-priority use "
        "cases with their triggering actors, preconditions, and verifiable outcomes (extended "
        "specifications appear in Appendix H).",
    )

    add_styled_table(
        doc,
        caption="Table 4.1: Summary of Core System Use Cases and Actor Interactions",
        headers=["ID", "Use Case Name", "Primary Actor(s)", "Precondition", "Postcondition / Outcome"],
        rows=[
            ["UC2", "Explore Map & Filter Rooms", "Tenant, Guest", "Internet connection; map viewport loaded", "Clustered pins and room cards reflect active Region–District–Mtaa, price, and amenity filters."],
            ["UC3", "Request Viewing & Book Room", "Tenant", "Authenticated user; room status is AVAILABLE", "Booking persisted (PENDING), mobile money reference captured, owner notified via FCM/in-app alert."],
            ["UC5", "Generate AI Room Layout", "Tenant, Owner", "Authenticated user; valid room photo and prompt", "Gemini API returns furnished room visualization rendered inside AIRoomArrangerDialog."],
            ["UC6", "Post Property & Rooms", "Owner, Verified Dalali", "Authenticated OWNER or verified DALALI", "Property and child room records saved with GPS coordinates, images, amenities, and authorization flag."],
            ["UC7", "Authorize Dalali", "Property Owner", "Active property owned by user; target broker exists", "owner_authorized set to true and dalali_id bound, displaying verified agent badge to tenants."],
            ["UC9", "Verify Users & Audit Logs", "Administrator", "Authenticated ADMIN or SUPER_ADMIN", "User verification_status updated (VERIFIED/REJECTED) and immutable audit entry recorded."],
        ],
        col_widths_cm=[1.2, 3.0, 2.4, 3.8, 5.4],
    )

    add_body(
        doc,
        "Table 4.1 confirms that every core actor workflow directly realizes functional "
        "requirements FR01–FR12 defined in Chapter 3.",
    )

    add_section_heading(doc, "4.5 System and Process Modelling")
    add_body(
        doc,
        "Three dynamic UML diagrams capture the most critical runtime workflows of ROOMIFY: "
        "geospatial discovery and booking, four-step property publishing, and generative AI room "
        "arrangement. First, Figure 4.3 presents the sequence diagram for map-based room "
        "discovery, viewing reservation, and owner notification.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_3",
        caption="Figure 4.3: Sequence Diagram for Geospatial Room Discovery and Viewing Booking",
        description="UML Sequence Diagram across Tenant, KMP Client, Spring Boot API, PostgreSQL, "
                    "and Firebase Cloud Messaging showing filtered GET /api/rooms and POST /api/bookings.",
    )

    add_body(
        doc,
        "Figure 4.3 illustrates how client filtering remains lightweight via server-side "
        "parameterized queries, while booking creation atomically persists reservation state and "
        "triggers asynchronous owner notification without blocking the tenant's confirmation "
        "response. Second, Figure 4.4 models the four-step property posting and verification "
        "activity workflow executed by landlords and brokers inside PostRoom.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_4",
        caption="Figure 4.4: Activity Diagram for Four-Step Property Posting and Verification",
        description="UML Activity Diagram showing OWNER vs DALALI verification gate followed by "
                    "Step 1 (Type/Units), Step 2 (Map Pin/Region/Mtaa), Step 3 (Price/Viewing Fee), "
                    "Step 4 (Media Upload), validation, and live map publication.",
    )

    add_body(
        doc,
        "As Figure 4.4 shows, broker verification acts as an explicit quality gate before listing "
        "creation, preventing unverified agents from injecting fraudulent or duplicate rooms into "
        "the marketplace while guiding legitimate owners smoothly through spatial pin placement "
        "and transparent fee entry. Third, Figure 4.5 models the generative AI room arrangement "
        "workflow handled by AIController and AIService.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_5",
        caption="Figure 4.5: Sequence Diagram for Generative AI Room Arrangement Visualization",
        description="UML Sequence Diagram across Tenant/Owner, AIRoomArrangerDialog, AIService, "
                    "and Google Gemini API illustrating image downscaling and primary/fallback model chain.",
    )

    add_body(
        doc,
        "Figure 4.5 highlights the built-in resilience of AIService: server-side image downscaling "
        "keeps mobile upload latency manageable, while an automatic fallback model chain prevents "
        "external API rate limits from breaking the user experience (directly fulfilling NFR05).",
    )

    add_section_heading(doc, "4.6 Database Design")
    add_body(
        doc,
        "ROOMIFY uses a normalized relational schema implemented in PostgreSQL 17.5. Figure 4.6 "
        "presents the Crow's-Foot Entity-Relationship Diagram (ERD) covering the ten core entities "
        "governing users, properties, rooms, bookings, payments, messaging, and furniture commerce.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_6",
        caption="Figure 4.6: Crow's-Foot Entity-Relationship Diagram of the ROOMIFY Database",
        description="Crow's-Foot ERD of 10 core tables: USERS, PROPERTIES, ROOMS, ROOM_IMAGES, "
                    "BOOKINGS, PAYMENTS, SHOPS, FURNITURE, CHAT_MESSAGES, and REVIEWS.",
    )

    add_body(
        doc,
        "Figure 4.6 demonstrates Third Normal Form (3NF) decomposition: separating PROPERTIES from "
        "ROOMS enables a single landlord to list an entire multi-unit residential compound while "
        "tracking individual room occupancy, pricing, images, and optional broker delegation "
        "(dalali_id, owner_authorized) independently. Supporting satellite tables "
        "(property_images, room_amenities, room_rules, furniture_images, shop_images, favorites, "
        "notification_tokens, in_app_notifications, media_assets, and audit_logs) extend this core "
        "schema without duplicating parent records. Table 4.2 summarizes the principal entities "
        "and integrity constraints.",
    )

    add_styled_table(
        doc,
        caption="Table 4.2: Core Relational Database Entities and Structural Descriptions",
        headers=["Entity / Table", "PK", "Key Foreign Keys", "Domain Role & Key Constraints"],
        rows=[
            ["users", "id", "—", "Stores credentials, role (TENANT, OWNER, DALALI, ADMIN), verification_status, and optional nida_number; email unique."],
            ["properties", "id", "owner_id -> users(id)", "Represents parent buildings or compounds with Tanzanian region, district, mtaa, and GPS coordinates."],
            ["rooms", "id", "property_id, owner_id, dalali_id", "Stores individual rentable units, TZS rent, distance_from_road, has_viewing_fee, owner_authorized, and status."],
            ["bookings", "id", "room_id, tenant_id", "Tracks viewing appointments and lease reservations with date bounds and workflow state (PENDING, CONFIRMED, CANCELLED)."],
            ["payments", "id", "booking_id -> bookings(id)", "Records mobile money provider, unique transaction reference_code, amount in TZS, and settlement state."],
            ["shops & furniture", "id", "owner_id, shop_id", "Models geo-tagged local furniture vendors and inventory items linked to the marketplace map and AI arranger."],
            ["chat_messages & reviews", "id", "sender_id, receiver_id, room_id", "Persists real-time conversation history and verified tenant ratings (1–5 range check)."],
        ],
        col_widths_cm=[3.2, 1.1, 3.7, 7.8],
    )

    add_body(
        doc,
        "Table 4.2 confirms that referential integrity, unique identity constraints, and explicit "
        "status enumerations protect data consistency across concurrent multi-role operations.",
    )

    add_section_heading(doc, "4.7 User Interface Design")
    add_body(
        doc,
        "Because over 99 percent of Tanzanian internet access occurs via smartphones [2], ROOMIFY "
        "adopts a mobile-first, adaptive responsive interface using Material 3 in Compose "
        "Multiplatform. On desktop viewports (>= 900 dp), the primary discovery screen displays a "
        "persistent left preferences sidebar alongside a full-height interactive Google Map. On "
        "small smartphones (<= 600 dp), the interface collapses the filter sidebar by default into "
        "a compact bottom sheet toggle, freeing maximum map area, enforcing edge-to-edge system "
        "bar and keyboard (IME) insets, and ensuring all interactive controls maintain >= 48 dp "
        "touch targets without horizontal clipping. Figure 4.7 illustrates the responsive wireframe "
        "structure across mobile and desktop viewports.",
    )

    add_figure_block(
        doc,
        fig_id="fig_4_7",
        caption="Figure 4.7: Responsive Multi-Viewport Wireframe Architecture for Mobile and Web",
        description="Side-by-side responsive wireframe comparison: Mobile (360–412 dp) compact top "
                    "bar + full-height clustered map + collapsible bottom filter sheet vs. Desktop "
                    "(>= 900 dp) split two-pane sidebar and expanded map workspace.",
    )

    add_body(
        doc,
        "Figure 4.7 demonstrates how ROOMIFY prevents overlapping controls and hidden map details "
        "on compact screens while preserving rapid multi-filter productivity on desktop browsers. "
        "Notably, navigating away from the map route automatically unmounts and collapses the "
        "floating map overlay so that secondary screens (such as Property Details, 4-Step Posting "
        "Wizard, Chat, and Dashboards) render unobstructed. Additional prototype wireframe "
        "references and screenshot verification placeholders are catalogued in Appendix D.",
    )

    # =========================================================================
    # CHAPTER 5: CONCLUSION AND RECOMMENDATIONS
    # =========================================================================
    add_chapter_heading(doc, "CHAPTER 5: CONCLUSION AND RECOMMENDATIONS", page_break=True)

    add_section_heading(doc, "5.1 Introduction")
    add_body(
        doc,
        "This chapter summarizes mid-semester achievements on the ROOMIFY project, evaluates "
        "current progress against the four specific objectives, highlights technical and practical "
        "contributions, offers targeted recommendations, and outlines the execution plan for "
        "Semester 2.",
    )

    add_section_heading(doc, "5.2 Conclusion")
    add_body(
        doc,
        "Urban rental housing discovery in Tanzania suffers from fragmented informal listings, "
        "unverifiable brokers, non-transparent viewing fees, and disconnected furnishing "
        "workflows. During the first semester, this project rigorously analyzed these local "
        "challenges, synthesized peer-reviewed literature and Tanzanian market statistics, "
        "specified twelve traceable functional and six measurable non-functional requirements, and "
        "engineered a comprehensive cross-platform architecture for ROOMIFY. By uniting Kotlin "
        "Multiplatform and Compose Multiplatform clients with a Spring Boot, PostgreSQL, "
        "WebSocket, and Google Gemini backend, the design addresses both technical maintainability "
        "and local socio-economic realities—including Region–District–Mtaa spatial hierarchies, "
        "bilingual Swahili–English accessibility, owner-authorized madalali, and mobile-first "
        "ergonomics. The completed design models and operational foundational modules confirm that "
        "ROOMIFY is technically sound and positioned for full-scale testing and user evaluation in "
        "the second semester.",
    )

    add_section_heading(doc, "5.3 Achievement of Objectives")
    add_body(doc, "Mid-semester progress aligns cleanly with the project schedule across all four Specific Objectives:")
    add_bullet(doc, "SO1 (Requirements Specification — Achieved): ", "Stakeholder needs, regulatory constraints under the Tanzania PDPA (2022), and traceable requirements (FR01–FR12, NFR01–NFR06) have been fully specified.")
    add_bullet(doc, "SO2 (System Architecture, Database, and UI Design — Achieved): ", "The three-tier architecture, UML models, 3NF PostgreSQL schema, and mobile-first responsive UI wireframes are complete and verified.")
    add_bullet(doc, "SO3 (Implementation — Substantially In Progress): ", "Core Spring Boot controllers (19 endpoints), JWT security, PostgreSQL schema, KMP Android/Web clients, interactive maps, 4-step listing wizard, chat, furniture marketplace, and Gemini AI room arranger are implemented as an integrated prototype.")
    add_bullet(doc, "SO4 (Verification and Evaluation — Scheduled for Semester 2): ", "Automated test suites, ISO/IEC 25010 performance benchmarks, and structured User Acceptance Testing (UAT) with Dar es Salaam participants will be executed and reported in the final report.")

    add_section_heading(doc, "5.4 Contributions")
    add_body(
        doc,
        "At the mid-semester stage, ROOMIFY delivers three primary contributions. First, it "
        "establishes a localized PropTech architecture that formalizes Tanzanian informal "
        "brokerage through explicit owner-authorization metadata rather than attempting to "
        "displace local madalali abruptly. Second, it introduces a unified housing-to-furnishing "
        "pipeline combining geo-tagged local furniture shops with generative AI room "
        "visualization. Third, it validates Kotlin Multiplatform and Compose Multiplatform as a "
        "practical, single-codebase strategy for delivering responsive Android and WebAssembly "
        "experiences tailored to mobile-dominant African markets.",
    )

    add_section_heading(doc, "5.5 Recommendations")
    add_body(doc, "Based on findings during analysis and early prototype testing, we recommend four actions for stakeholders and future engineering iterations:")
    for label, text in [
        ("1. Standardize Digital Broker Verification: ", "Municipal authorities and real estate associations should establish an open verification registry allowing platforms like ROOMIFY to validate madalali credentials programmatically."),
        ("2. Prioritize Low-Bandwidth Media Optimization: ", "Local PropTech developers should enforce client-side image compression and lazy tile loading to keep data costs minimal for prepaid mobile users."),
        ("3. Adopt Bilingual Design from Inception: ", "Engineering teams building consumer platforms in Tanzania should externalize English and Swahili strings in sprint one rather than retrofitting localization late in development."),
        ("4. Enforce Explicit Viewing-Fee Transparency: ", "Digital rental marketplaces should require mandatory upfront disclosure of viewing fees and refund conditions to curb tenant exploitation."),
    ]:
        add_numbered(doc, label, text)

    add_section_heading(doc, "5.6 Future Work")
    add_body(doc, "Work in Semester 2 will concentrate on four concrete deliverables to transition ROOMIFY from mid-semester prototype to evaluated final system:")
    for label, text in [
        ("1. Comprehensive System Testing and UAT: ", "Execute the full test matrix in Appendix F, including unit, API integration, security negative checks, load benchmarking against NFR01, and SUS usability testing with Dar es Salaam tenants and landlords."),
        ("2. Payment Service Provider (PSP) Sandbox Integration: ", "Connect PaymentController to a Tanzanian mobile money aggregator sandbox (e.g., Selcom, Pesapal, or AzamPay) to validate live webhook callbacks and automated booking confirmation."),
        ("3. Offline Caching and Media Compression: ", "Add local caching for recently viewed rooms and client-side WebP/JPEG compression to improve resilience under intermittent 3G/4G connections."),
        ("4. Final Production Hardening and Deployment: ", "Finalize Android APK release signing, Vercel Wasm optimization, and Fly.io production monitoring for the final project demonstration."),
    ]:
        add_numbered(doc, label, text)

    # =========================================================================
    # REFERENCES (IEEE Style, 20 verified references in exact order of citation)
    # =========================================================================
    add_chapter_heading(doc, "REFERENCES", page_break=True)

    references = [
        "[1] National Bureau of Statistics (NBS) and Office of the Chief Government Statistician (OCGS), 2022 Population and Housing Census: Administrative Units Population Distribution Report and Housing Condition, Household Amenities and Assets Thematic Report. Dodoma, Tanzania: United Republic of Tanzania, Dec. 2022. [Online]. Available: https://www.nbs.go.tz (accessed May 2026).",
        "[2] Tanzania Communications Regulatory Authority (TCRA), Communications Statistics Report: Quarter Ending December 2025. Dar es Salaam, Tanzania: TCRA, 2025. [Online]. Available: https://www.tcra.go.tz (accessed May 2026).",
        "[3] A. Panman and N. Lozano Gracia, \"Making Room for Renters: Understanding and Supporting Rental Markets in the Global South — Evidence from Dar es Salaam, Tanzania,\" World Bank Policy Research Working Paper, no. 9579, Mar. 2021, doi: 10.1596/1813-9450-9579.",
        "[4] M. H. Andreasen, G. McGranahan, G. Steel, and S. S. Khan, \"Self-builder landlordism: Exploring the supply and production of private rental housing in Dar es Salaam and Mwanza,\" Journal of Housing and the Built Environment, vol. 36, pp. 1011–1031, 2021, doi: 10.1007/s10901-020-09792-y.",
        "[5] F. Komu and S. Ramparsad, Urban Rental Housing Markets in Tanzania: Rental Housing Supply Ecosystems in Dar es Salaam and Dodoma. Parkview, South Africa: Centre for Affordable Housing Finance in Africa (CAHF), 2022. [Online]. Available: https://housingfinanceafrica.org (accessed May 2026).",
        "[6] A. R. Mbumilla, P. Padayachee, P. M. Maweu, and O. Myslimi, \"Factors affecting formalization initiative of real estate agents in Tanzania,\" International Journal of Business Management and Economic Review (IJBMER), vol. 7, no. 2, pp. 1–16, 2024, doi: 10.35409/IJBMER.2024.3612.",
        "[7] F. Nyanda, \"The effect of proximity and spatial dependence on the house price index for Dar es Salaam,\" International Journal of Housing Markets and Analysis, vol. 17, no. 4, pp. 865–884, 2024, doi: 10.1108/IJHMA-09-2022-0136.",
        "[8] A. C. Aydinoglu, R. Bovkir, I. Colkesen, E. C. Seyrek, and M. S. Bilgin, \"Developing a mobile application with geo-analytic tools to perform real estate valuation within smart cities,\" Survey Review, vol. 57, no. 400, pp. 1–19, Mar. 2024, doi: 10.1080/00396265.2024.2324225.",
        "[9] M. Stojkov, D. Dragan, and M. Mirković, \"Code sharing techniques and architectural patterns in Kotlin Multiplatform Mobile applications,\" in Proc. IEEE Zooming Innovation in Consumer Technologies Conference (ZINC), Novi Sad, Serbia, May 2023, pp. 132–137, doi: 10.1109/ZINC58345.2023.10173837.",
        "[10] I. F. Afina, A. A. Ilham, and M. Yusuf, \"Performance analysis of Kotlin Multiplatform on Android in a Model-View-Intent (MVI) architecture pattern,\" in Proc. International Conference on Computer and Applications (ICCA), 2025, pp. 1–6, doi: 10.1109/ICCA66035.2025.11430736.",
        "[11] S.-Y. Wang, W. Su, S. Chen, C.-Y. Tsai, M. Misztal, K. M. Cheng, A. Lin, Y. Chen, and M. Y. Chen, \"RoomDreaming: Generative-AI approach to facilitating iterative, preliminary interior design exploration,\" in Proc. 2024 CHI Conference on Human Factors in Computing Systems (CHI '24), Honolulu, HI, USA, May 2024, Art. no. 379, pp. 1–20, doi: 10.1145/3613904.3642901.",
        "[12] J. Chen, Z. Shao, X. Zheng, K. Zhang, and J. Yin, \"Integrating aesthetics and efficiency: AI-driven diffusion models for visually pleasing interior design generation,\" Scientific Reports, vol. 14, Art. no. 3496, Feb. 2024, doi: 10.1038/s41598-024-53318-3.",
        "[13] A. F. Nugraha, H. Kabetta, I. K. S. Buana, and R. B. Hadiprakoso, \"Performance and security comparison of JSON Web Tokens (JWT) and Platform Agnostic Security Tokens (PASETO) on RESTful APIs,\" in Proc. IEEE International Conference on Cryptography, Informatics, and Cybersecurity (ICoCICs), Bogor, Indonesia, Aug. 2023, pp. 15–22, doi: 10.1109/ICoCICs58778.2023.10277377.",
        "[14] A. R. Nasab, M. Shahin, S. A. H. Raviz, P. Liang, A. Mashmool, and V. Lenarduzzi, \"An empirical study of security practices for microservices systems,\" Journal of Systems and Software, vol. 198, Art. no. 111563, Apr. 2023, doi: 10.1016/j.jss.2022.111563.",
        "[15] R. Fielding, M. Nottingham, and J. Reschke, \"HTTP Semantics,\" Internet Engineering Task Force (IETF), RFC 9110, Jun. 2022, doi: 10.17487/RFC9110.",
        "[16] Systems and software engineering — Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model, ISO/IEC Standard 25010:2023, International Organization for Standardization, Nov. 2023.",
        "[17] K. Cholaraja, V. M, S. D. B, R. M. V. S, and R. N. S, \"Justrent (A House Rental Management System),\" in Proc. 10th International Conference on Advanced Computing and Communication Systems (ICACCS), Coimbatore, India, Mar. 2024, vol. 1, pp. 2483–2487, doi: 10.1109/ICACCS60874.2024.10717280.",
        "[18] S. S. Diaz, J. R. M. C. Layos, C. A. O. Pagaduan, R. L. G. Sarmiento, A. G. T. Sison, and E. A. Serrano, \"RoomMeet: A Renting Mobile Application,\" in Proc. ACM International Conference, 2024, doi: 10.1145/3654522.3654606.",
        "[19] A. L. Monteverde, J. J. S. Maderazo, K. C. M. Cruz, and N. A. Magnaye, \"A web-based rental house smart finder using rapid application development basis for evaluation of ISO 25010,\" International Journal of Management, vol. 1, no. 1, pp. 1–12, Apr. 2023, doi: 10.54536/ijm.v1i1.1464.",
        "[20] United Republic of Tanzania, The Personal Data Protection Act, 2022 (Act No. 11 of 2022). Dodoma, Tanzania: Government Printer, Nov. 2022. [Online]. Available: https://www.parliament.go.tz (accessed May 2026).",
    ]
    for ref in references:
        p = doc.add_paragraph(style="Normal")
        p.paragraph_format.left_indent = Cm(0.85)
        p.paragraph_format.first_line_indent = Cm(-0.85)
        p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.SINGLE
        p.paragraph_format.space_after = Pt(6)
        r = p.add_run(ref)
        r.font.size = Pt(11)

    # =========================================================================
    # APPENDICES A–H
    # =========================================================================
    add_chapter_heading(doc, "APPENDICES", page_break=True)

    # Appendix A
    add_section_heading(doc, "Appendix A: Requirements Elicitation Questionnaire")
    add_body(
        doc,
        "Target Respondents: Urban tenants (university students, young professionals), landlords, "
        "local brokers (madalali), and furniture vendors in Dar es Salaam. Anonymous; compliant "
        "with the Tanzania Personal Data Protection Act, 2022.",
    )
    for num, q in [
        ("1. ", "Primary role: [ ] Tenant / Student   [ ] Property Owner   [ ] Dalali (Broker)   [ ] Furniture Shop Owner"),
        ("2. ", "District of residence or operation: [ ] Kinondoni   [ ] Ubungo   [ ] Ilala   [ ] Temeke   [ ] Kigamboni"),
        ("3. ", "Primary device used online: [ ] Android Smartphone   [ ] iPhone   [ ] Laptop / Desktop"),
        ("4. ", "Preferred application language: [ ] English   [ ] Kiswahili   [ ] Both"),
        ("5. ", "(Likert 1–5) Finding an accurate room location and walking distance to the main road is difficult today."),
        ("6. ", "(Likert 1–5) Unclear or non-refundable viewing fees reduce my trust in current rental listings."),
        ("7. ", "(Likert 1–5) Knowing whether a dalali is officially authorized by the landlord increases my confidence."),
        ("8. ", "(Likert 1–5) Finding nearby furniture shops and judging whether furniture fits my room is time-consuming."),
        ("9. ", "Priority ROOMIFY features (select all): Map & Mtaa Pin | Verified Dalali Badge | Transparent Viewing Fee | In-App Chat | Mobile Money Tracking | Furniture Map & AI Room Preview."),
        ("10. ", "Open comment: What single improvement would most simplify renting or listing a room in Tanzania?"),
    ]:
        add_numbered(doc, num, q, bold_label=True)

    # Appendix B
    add_section_heading(doc, "Appendix B: Semi-Structured Stakeholder Interview Guide")
    add_bullet(doc, "Landlords (Self-Builder Owners): ", "How do you advertise vacant units today? What issues arise with informal madalali? What details do you need before confirming a tenant viewing request?")
    add_bullet(doc, "Local Brokers (Madalali): ", "How do you coordinate viewings across landlords in your Mtaa? Would an owner-authorized digital badge help you close legitimate rentals faster?")
    add_bullet(doc, "Furniture Vendors: ", "How do new tenants discover your showroom? Which product attributes (dimensions, material, TZS price, delivery radius) matter most online?")

    # Appendix C
    add_section_heading(doc, "Appendix C: Informed Consent and Ethical Clearance Template")
    add_body(
        doc,
        "You are invited to participate voluntarily in an academic requirements-gathering and "
        "usability study for the ROOMIFY Final Year Project at CoICT, University of Dar es Salaam. "
        "No sensitive personal identifiers (such as NIDA numbers or mobile money PINs) are "
        "collected. In compliance with the Tanzania Personal Data Protection Act, 2022 (Act No. 11 "
        "of 2022), all responses are anonymized and used exclusively for academic research. You may "
        "withdraw at any time without penalty.",
    )
    add_body(
        doc,
        "Participant Code / Initials: ________________   Date: ____/____/2026      "
        "Researcher Signature: ________________   Date: ____/____/2026",
    )

    # Appendix D
    add_section_heading(doc, "Appendix D: Prototype UI Wireframes and Screenshot Index")
    add_body(
        doc,
        "Supplementary prototype screenshots captured from Android Emulator and Web Browser are "
        "indexed below for archival reference (replace with cropped PNG captures in the Final Report).",
    )
    add_styled_table(
        doc,
        caption="",
        headers=["Ref. ID", "Screen / Component", "Source Path", "Viewport"],
        rows=[
            ["UI-D1", "Mobile Clustered Map & Bottom Preferences Sheet", "webApp/.../roomify-map.js & MapContent.kt", "360x800 dp"],
            ["UI-D2", "Desktop Split-Pane Discovery & Sidebar", "shared/.../App.kt & roomify-map.js", "1440x900 px"],
            ["UI-D3", "Four-Step Property Posting Wizard", "shared/.../PostRoom.kt", "Mobile & Web"],
            ["UI-D4", "Property Details & Mobile Money Checkout", "PropertyDetailsScreen.kt & BookingScreen.kt", "Mobile & Web"],
            ["UI-D5", "Real-Time Chat & Bilingual Dashboards", "ChatScreen.kt & OwnerDashboardScreen.kt", "Mobile & Web"],
            ["UI-D6", "Furniture Map & AI Room Arranger Dialog", "MarketMapScreen.kt & AIRoomArrangerDialog.kt", "Mobile & Web"],
        ],
        col_widths_cm=[1.8, 5.4, 5.8, 2.8],
    )

    # Appendix E
    add_section_heading(doc, "Appendix E: Key Source Code Excerpts and Repository Link")
    add_body(
        doc,
        "[Insert GitHub / GitLab Repository URL before final submission]",
        bold_prefix="Project Repository URL: ",
    )
    add_code_block(
        doc,
        "Excerpt E.1: Generative AI Room Arrangement Fallback Logic (AIService.java)",
        """
public Map<String, Object> arrangeRoom(String imageBase64, String prompt) {
    String resized = downscaleImageIfNeeded(imageBase64, MAX_IMAGE_DIM);
    for (String model : List.of(primaryImageModel, fallbackImageModel)) {
        Optional<String> generated = invokeGeminiImageApi(model, resized, prompt);
        if (generated.isPresent()) {
            return Map.of("status", "success", "model", model, "image", generated.get());
        }
    }
    throw new IllegalStateException("All Gemini room arrangement models failed.");
}
        """,
    )
    add_code_block(
        doc,
        "Excerpt E.2: Geospatial & Broker-Authorization Room Schema (database/database.sql)",
        """
CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT REFERENCES properties(id) ON DELETE SET NULL,
    owner_id BIGINT NOT NULL REFERENCES users(id),
    dalali_id BIGINT REFERENCES users(id),
    region VARCHAR(100), district VARCHAR(100), mtaa VARCHAR(150),
    latitude DOUBLE PRECISION, longitude DOUBLE PRECISION,
    distance_from_road DOUBLE PRECISION,
    price NUMERIC(12, 2) NOT NULL,
    has_viewing_fee BOOLEAN DEFAULT FALSE,
    owner_authorized BOOLEAN DEFAULT FALSE,
    status VARCHAR(30) DEFAULT 'AVAILABLE'
);
        """,
    )

    # Appendix F
    add_section_heading(doc, "Appendix F: Mid-Semester Test Plan and Traceability Matrix")
    add_styled_table(
        doc,
        caption="",
        headers=["Test ID", "Req.", "Test Scenario & Method", "Expected Outcome", "Status"],
        rows=[
            ["TC01", "FR01, NFR02", "Register TENANT & DALALI, authenticate via JWT, probe ADMIN route with tenant token.", "Auth returns 200 + JWT; unauthorized admin route returns HTTP 403.", "Drafted"],
            ["TC02", "FR02, NFR03", "Toggle EN <-> SW on 360 dp smartphone and desktop viewports.", "All UI copy translates cleanly without overflow or clipped controls.", "Verified"],
            ["TC03", "FR03, NFR01", "Filter /api/rooms by Dar es Salaam region, district, Mtaa, and rent.", "Map clusters update accurately; API p95 latency <= 500 ms.", "Load test Sem 2"],
            ["TC04", "FR04, FR05", "Execute 4-step property wizard as owner and as unverified broker.", "Owner listing persists; unverified broker blocked until verified.", "Passing"],
            ["TC05", "FR06, FR07", "Book room with M-Pesa/Airtel Money selection and verify alert.", "Booking saved (PENDING), payment intent logged, FCM alert queued.", "Sem 2"],
            ["TC06", "FR08", "Send STOMP WebSocket messages between Android and Web sessions.", "Real-time delivery < 1 s and persistence in chat_messages.", "Verified"],
            ["TC07", "FR09, FR10", "Browse furniture pin and invoke /api/ai/arrange-room with photo.", "Furnished visualization returned; fallback activates on primary timeout.", "Verified"],
            ["TC08", "FR12, NFR05", "Approve pending broker in Admin Dashboard and inspect audit_logs.", "Verification updates to VERIFIED; immutable audit entry logged.", "Sem 2"],
        ],
        col_widths_cm=[1.5, 2.2, 5.2, 4.9, 2.0],
    )

    # Appendix G
    add_section_heading(doc, "Appendix G: Project Work Plan, Schedule, and Budget")
    add_styled_table(
        doc,
        caption="",
        headers=["Project Phase / Milestone", "Timeline", "Deliverable", "Status"],
        rows=[
            ["Literature Review & Problem Definition", "Months 1–2", "Chapter 1 & Chapter 2 synthesis", "Completed"],
            ["Requirements Elicitation (Field & Docs)", "Months 2–3", "FR01–FR12, NFR01–NFR06", "Completed"],
            ["System Architecture, UML & DB Design", "Months 3–4", "Chapter 4 models & PostgreSQL schema", "Completed"],
            ["Core Backend & KMP Prototype Sprints", "Months 4–5", "Working Android/Web & Spring Boot prototype", "In Progress"],
            ["Mid-Semester Report & Defense", "Month 4–5", "Approved Mid-Semester Report", "Current"],
            ["PSP Sandbox, Caching & UI Hardening", "Months 5–6", "Mobile money webhook & offline polish", "Planned"],
            ["ISO 25010 Testing & Dar es Salaam UAT", "Months 6–7", "Evaluation dataset & SUS score", "Planned"],
            ["Final FYP Report & Final Defense", "Months 7–8", "Complete thesis & live deployment", "Planned"],
        ],
        col_widths_cm=[5.2, 2.4, 5.8, 2.4],
    )

    add_styled_table(
        doc,
        caption="",
        headers=["Budget Item", "Quantity / Duration", "Unit Cost (TZS)", "Total (TZS)"],
        rows=[
            ["Mobile Internet & Field Survey Data Bundles", "8 Months", "30,000", "240,000"],
            ["Cloud Hosting & Domain (Fly.io / DB / DNS)", "6 Months", "25,000", "150,000"],
            ["API Quota Reserve (Google Maps & Gemini)", "Project Lifecycle", "80,000", "80,000"],
            ["Printing, Binding & Stationery", "4 Copies", "20,000", "80,000"],
            ["Local Transport for Field Data Collection", "Dar es Salaam Visits", "50,000", "50,000"],
            ["Total Estimated Budget", "", "", "600,000"],
        ],
        col_widths_cm=[7.0, 3.4, 2.7, 2.7],
    )

    # Appendix H
    add_section_heading(doc, "Appendix H: Extended Use Case Specifications and Data Dictionary")
    add_body(
        doc,
        "Extended specification for UC6 (Post Property and Rooms): Authenticated OWNER or VERIFIED "
        "DALALI users navigate the four-step PostRoom wizard—(1) selecting property type and unit "
        "count, (2) setting map coordinates and Region–District–Mtaa, (3) entering monthly TZS "
        "rent, amenities, rules, and explicit viewing-fee flags, and (4) uploading photographs via "
        "MediaController. Unverified brokers are gated before publication, and missing coordinates "
        "prevent invalid persistence.",
    )
    add_styled_table(
        doc,
        caption="",
        headers=["Column (rooms)", "SQL Type", "Nullable", "Constraint / Description"],
        rows=[
            ["id", "BIGSERIAL", "No", "Primary key uniquely identifying each rentable room/unit."],
            ["property_id", "BIGINT", "Yes", "FK -> properties(id) linking child rooms to multi-unit buildings."],
            ["owner_id", "BIGINT", "No", "FK -> users(id) of the legal property owner."],
            ["dalali_id", "BIGINT", "Yes", "FK -> users(id) of an assigned broker, if applicable."],
            ["region / district / mtaa", "VARCHAR(100–150)", "Yes", "Tanzanian three-level administrative location hierarchy."],
            ["latitude / longitude", "DOUBLE PRECISION", "Yes", "WGS-84 geographic coordinates for Android and Web maps."],
            ["distance_from_road", "DOUBLE PRECISION", "Yes", "Estimated proximity from nearest primary road."],
            ["price", "NUMERIC(12,2)", "No", "Monthly rental fee in Tanzanian Shillings (TZS)."],
            ["has_viewing_fee", "BOOLEAN", "No", "Mandatory disclosure flag indicating whether a viewing fee applies."],
            ["owner_authorized", "BOOLEAN", "No", "True when owner explicitly approves broker representation."],
            ["status", "VARCHAR(30)", "No", "Unit lifecycle state (AVAILABLE, BOOKED, OCCUPIED, INACTIVE)."],
        ],
        col_widths_cm=[3.4, 3.0, 1.6, 7.8],
    )


def main() -> None:
    doc = Document()
    apply_a4_margins(doc.sections[0])
    setup_styles(doc)
    enable_update_fields_on_open(doc)

    build_front_matter_unnumbered(doc)
    build_front_matter_roman(doc)
    build_main_chapters(doc)

    OUTPUT_DOCX.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(OUTPUT_DOCX))
    print(f"Successfully generated: {OUTPUT_DOCX}")


if __name__ == "__main__":
    main()
