from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.shared import Cm, Pt, RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
import subprocess
import re

TEMPLATE = Path('/Users/telusmikolaj/Praca dyplomowa/wzor_dokumentacji_projektowej (1).docx')
OUTPUT = Path('/Users/telusmikolaj/Praca dyplomowa/iot-telemetry-platform/output/doc/dokumentacja_projektowa_iot_telemetry_platform.docx')
DIAGRAM_DOT = Path('/Users/telusmikolaj/Praca dyplomowa/iot-telemetry-platform/docs/diagrams/iot-architecture.dot')
DIAGRAM_PNG = Path('/Users/telusmikolaj/Praca dyplomowa/iot-telemetry-platform/output/doc/assets/iot-architecture-graphviz.png')
DIAGRAM_SVG = Path('/Users/telusmikolaj/Praca dyplomowa/iot-telemetry-platform/output/doc/assets/iot-architecture-graphviz.svg')


def clear_document(doc: Document):
    body = doc._body._element
    for child in list(body):
        if child.tag == qn('w:sectPr'):
            continue
        body.remove(child)


def set_margins(doc: Document):
    for section in doc.sections:
        section.top_margin = Cm(2.5)
        section.bottom_margin = Cm(2.5)
        section.left_margin = Cm(2.5)
        section.right_margin = Cm(2.5)


def set_run_font(run, size=11, bold=False, italic=False, color=None, name='Times New Roman'):
    run.font.name = name
    run._element.rPr.rFonts.set(qn('w:eastAsia'), name)
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    if color:
        run.font.color.rgb = RGBColor(*color)


def add_p(doc_or_cell, text='', style=None, align=None, size=11, bold=False, italic=False):
    p = doc_or_cell.add_paragraph(style=style) if style else doc_or_cell.add_paragraph()
    if align is not None:
        p.alignment = align
    if text:
        run = p.add_run(text)
        set_run_font(run, size=size, bold=bold, italic=italic)
    return p




def add_h2(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run(text)
    set_run_font(run, size=13, bold=True)
    return p

def add_bullet(doc_or_cell, text):
    p = doc_or_cell.add_paragraph()
    run = p.add_run('• ' + text)
    set_run_font(run, size=10.5)
    return p


def add_number(doc_or_cell, text):
    p = doc_or_cell.add_paragraph()
    run = p.add_run(text)
    set_run_font(run, size=10.5)
    return p


def add_code_block(doc, code, caption=None):
    table = doc.add_table(rows=2 if caption else 1, cols=1)
    set_fixed_table(table, [16.0], total_width_cm=16.0, align=WD_TABLE_ALIGNMENT.LEFT)
    cell = table.cell(0, 0)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    shade_cell(cell, 'F4F4F4')
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.EXACTLY
    p.paragraph_format.line_spacing = Pt(10)
    for i, line in enumerate(code.strip('\n').split('\n')):
        if i:
            p.add_run('\n')
        run = p.add_run(line)
        set_run_font(run, size=8, name='Consolas')
    if caption:
        caption_cell = table.cell(1, 0)
        cp = caption_cell.paragraphs[0]
        cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run = cp.add_run(caption)
        set_run_font(run, size=9, italic=True, name='Times New Roman')
    return table


def add_diagram_block(doc, diagram, caption):
    table = doc.add_table(rows=2, cols=1)
    set_fixed_table(table, [16.0], total_width_cm=16.0, align=WD_TABLE_ALIGNMENT.LEFT)
    cell = table.cell(0, 0)
    shade_cell(cell, 'F7F7F7')
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.EXACTLY
    p.paragraph_format.line_spacing = Pt(10)
    for i, line in enumerate(diagram.strip('\n').split('\n')):
        if i:
            p.add_run('\n')
        run = p.add_run(line)
        set_run_font(run, size=8, name='Consolas')
    caption_cell = table.cell(1, 0)
    cp = caption_cell.paragraphs[0]
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = cp.add_run(caption)
    set_run_font(run, size=9, italic=True, name='Times New Roman')
    return table


def _font(size, bold=False):
    path = '/System/Library/Fonts/Supplemental/Arial Bold.ttf' if bold else '/System/Library/Fonts/Supplemental/Arial.ttf'
    return ImageFont.truetype(path, size)


def _wrap_text(draw, text, font, max_width):
    words = text.split()
    lines = []
    current = ''
    for word in words:
        candidate = word if not current else current + ' ' + word
        if draw.textbbox((0, 0), candidate, font=font)[2] <= max_width:
            current = candidate
        else:
            if current:
                lines.append(current)
            current = word
    if current:
        lines.append(current)
    return lines


def _centered_text(draw, box, text, font, fill=(30, 41, 59), max_lines=4, line_gap=6):
    x1, y1, x2, y2 = box
    lines = _wrap_text(draw, text, font, x2 - x1 - 36)[:max_lines]
    line_h = font.size + line_gap
    total_h = len(lines) * line_h - line_gap
    y = y1 + ((y2 - y1) - total_h) / 2
    for line in lines:
        bbox = draw.textbbox((0, 0), line, font=font)
        x = x1 + ((x2 - x1) - (bbox[2] - bbox[0])) / 2
        draw.text((x, y), line, font=font, fill=fill)
        y += line_h


def _rounded_box(draw, box, title, subtitle, fill, outline, icon_text=None):
    x1, y1, x2, y2 = box
    draw.rounded_rectangle(box, radius=26, fill=fill, outline=outline, width=3)
    if icon_text:
        draw.ellipse((x1 + 22, y1 + 24, x1 + 76, y1 + 78), fill=(255, 255, 255), outline=outline, width=2)
        _centered_text(draw, (x1 + 22, y1 + 24, x1 + 76, y1 + 78), icon_text, _font(22, True), fill=outline, max_lines=1)
        text_box = (x1 + 90, y1 + 18, x2 - 18, y2 - 18)
    else:
        text_box = (x1 + 18, y1 + 18, x2 - 18, y2 - 18)
    title_font = _font(23, True)
    sub_font = _font(18)
    tx1, ty1, tx2, ty2 = text_box
    title_lines = _wrap_text(draw, title, title_font, tx2 - tx1)[:2]
    y = ty1 + 4
    for line in title_lines:
        draw.text((tx1, y), line, font=title_font, fill=(15, 23, 42))
        y += 31
    lines = _wrap_text(draw, subtitle, sub_font, tx2 - tx1)
    y += 4
    for line in lines[:4]:
        draw.text((tx1, y), line, font=sub_font, fill=(71, 85, 105))
        y += 24


def _arrow(draw, start, end, color=(71, 85, 105), width=5):
    draw.line((start, end), fill=color, width=width)
    ex, ey = end
    sx, sy = start
    if abs(ex - sx) >= abs(ey - sy):
        direction = 1 if ex > sx else -1
        points = [(ex, ey), (ex - 18 * direction, ey - 10), (ex - 18 * direction, ey + 10)]
    else:
        direction = 1 if ey > sy else -1
        points = [(ex, ey), (ex - 10, ey - 18 * direction), (ex + 10, ey - 18 * direction)]
    draw.polygon(points, fill=color)


def _label(draw, pos, text, fill=(51, 65, 85)):
    x, y = pos
    font = _font(17, True)
    bbox = draw.textbbox((0, 0), text, font=font)
    pad_x, pad_y = 12, 6
    draw.rounded_rectangle((x, y, x + bbox[2] + 2 * pad_x, y + bbox[3] + 2 * pad_y), radius=12, fill=(248, 250, 252), outline=(203, 213, 225))
    draw.text((x + pad_x, y + pad_y - 1), text, font=font, fill=fill)


def generate_architecture_diagram():
    DIAGRAM_PNG.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new('RGB', (1800, 1050), (248, 250, 252))
    draw = ImageDraw.Draw(img)

    # Decorative background bands.
    draw.rounded_rectangle((50, 50, 1750, 1000), radius=34, fill=(255, 255, 255), outline=(226, 232, 240), width=3)
    draw.rectangle((50, 50, 1750, 150), fill=(15, 23, 42))
    draw.text((90, 82), 'Architektura platformy IoT Telemetry', font=_font(38, True), fill=(255, 255, 255))
    draw.text((92, 126), 'Przepływ event-driven: symulacja -> Kafka -> przetwarzanie -> alerty -> obserwowalność', font=_font(20), fill=(203, 213, 225))

    # Column group labels.
    for x, text in [(90, 'ŹRÓDŁO DANYCH'), (450, 'BROKER ZDARZEŃ'), (840, 'MIKROSERWISY'), (1360, 'PERSYSTENCJA / WYJŚCIA')]:
        draw.text((x, 185), text, font=_font(17, True), fill=(100, 116, 139))

    simulator = (90, 260, 390, 410)
    kafka = (450, 310, 750, 560)
    ingest = (850, 230, 1190, 365)
    alert = (850, 445, 1190, 580)
    notification = (850, 660, 1190, 795)
    timescale = (1370, 225, 1685, 345)
    redis = (1370, 395, 1685, 515)
    grafana = (1370, 560, 1685, 715)
    mailhog = (1370, 735, 1685, 895)

    _rounded_box(draw, simulator, 'iot-simulator', 'Generuje zdarzenia TelemetryEvent dla temperatury, wilgotności i ciśnienia.', (232, 245, 233), (46, 125, 50), 'IoT')
    _rounded_box(draw, kafka, 'Apache Kafka', 'Topiki: raw-telemetry, alerts, raw-telemetry-dlt, alerts-dlt.', (237, 242, 255), (49, 46, 129), 'K')
    _rounded_box(draw, ingest, 'telemetry-ingest-service', 'Walidacja, zapis telemetryki, aktualizacja stanu urządzeń.', (239, 246, 255), (37, 99, 235), 'I')
    _rounded_box(draw, alert, 'alert-detection-service', 'Detekcja progowa i średnia krocząca; 1 zdarzenie = 1 alert.', (255, 247, 237), (234, 88, 12), 'A')
    _rounded_box(draw, notification, 'notification-service', 'Idempotentna wysyłka email/webhook oraz metryki kanałów.', (253, 242, 248), (190, 24, 93), 'N')
    _rounded_box(draw, timescale, 'TimescaleDB', 'Historia pomiarów i alertów.', (240, 253, 250), (13, 148, 136), 'DB')
    _rounded_box(draw, redis, 'Redis', 'device:state, alerts:active, dedup z TTL.', (254, 242, 242), (220, 38, 38), 'R')
    _rounded_box(draw, grafana, 'Grafana + Prometheus', 'Dashboardy telemetryki i obserwowalności.', (250, 245, 255), (126, 34, 206), 'G')
    _rounded_box(draw, mailhog, 'MailHog / webhook', 'Kanały powiadomień i scenariusz awarii.', (255, 251, 235), (202, 138, 4), '@')

    # Main arrows.
    _arrow(draw, (390, 335), (450, 400))
    _label(draw, (390, 280), 'raw-telemetry')
    _arrow(draw, (750, 375), (850, 300))
    _arrow(draw, (750, 435), (850, 510))
    _label(draw, (752, 338), 'grupy konsumentów')
    _arrow(draw, (1190, 300), (1370, 285))
    _arrow(draw, (1190, 330), (1370, 455))
    _arrow(draw, (1190, 510), (1370, 455))
    _arrow(draw, (1190, 510), (1370, 635))
    _arrow(draw, (1190, 725), (1370, 805))
    _label(draw, (1212, 252), 'zapis danych')
    _label(draw, (1212, 386), 'stan + dedup')
    _label(draw, (1212, 592), 'metryki')
    _label(draw, (1212, 748), 'email / webhook')

    # Alert and DLT loop.
    _arrow(draw, (1015, 580), (1015, 660), color=(190, 24, 93))
    _label(draw, (1030, 600), 'alerts')
    draw.line((590, 560, 590, 910, 1010, 910, 1010, 795), fill=(148, 163, 184), width=4)
    _arrow(draw, (1010, 910), (1010, 795), color=(148, 163, 184), width=4)
    _label(draw, (615, 878), 'DLT: izolacja błędnych komunikatów')

    # Observability footer.
    draw.rounded_rectangle((90, 890, 560, 955), radius=18, fill=(241, 245, 249), outline=(203, 213, 225))
    metric_lines = [
        'Metryki aplikacyjne:',
        'telemetry_ingested_total, alerts_generated_total, notifications_sent_total, kafka_consume_errors_total'
    ]
    y = 904
    for line in metric_lines:
        draw.text((115, y), line, font=_font(15, y == 904), fill=(51, 65, 85))
        y += 22

    img.save(DIAGRAM_PNG, quality=95)


def render_graphviz_diagram():
    DIAGRAM_PNG.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(['dot', '-Tsvg', str(DIAGRAM_DOT), '-o', str(DIAGRAM_SVG)], check=True)
    subprocess.run(['dot', '-Tpng', '-Gdpi=180', str(DIAGRAM_DOT), '-o', str(DIAGRAM_PNG)], check=True)


def shade_cell(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:fill'), fill)
    tc_pr.append(shd)


def set_fixed_table(table, widths_cm, total_width_cm=None, align=WD_TABLE_ALIGNMENT.LEFT):
    """Make table deterministic in Word Online: fixed layout, explicit grid and no autofit."""
    table.autofit = False
    table.allow_autofit = False
    table.alignment = align
    tbl = table._tbl
    tbl_pr = tbl.tblPr

    # Remove old preferred width / indent / layout nodes that Word Online may reinterpret.
    for tag in ('w:tblW', 'w:tblInd', 'w:tblLayout'):
        for el in list(tbl_pr.findall(qn(tag))):
            tbl_pr.remove(el)

    tbl_w = OxmlElement('w:tblW')
    width_twips = int((total_width_cm or sum(widths_cm)) * 567)
    tbl_w.set(qn('w:w'), str(width_twips))
    tbl_w.set(qn('w:type'), 'dxa')
    tbl_pr.append(tbl_w)

    tbl_ind = OxmlElement('w:tblInd')
    tbl_ind.set(qn('w:w'), '0')
    tbl_ind.set(qn('w:type'), 'dxa')
    tbl_pr.append(tbl_ind)

    layout = OxmlElement('w:tblLayout')
    layout.set(qn('w:type'), 'fixed')
    tbl_pr.append(layout)

    # Rebuild table grid explicitly.
    tbl_grid = tbl.tblGrid
    if tbl_grid is None:
        tbl_grid = OxmlElement('w:tblGrid')
        tbl.insert(0, tbl_grid)
    for child in list(tbl_grid):
        tbl_grid.remove(child)
    for w_cm in widths_cm:
        grid_col = OxmlElement('w:gridCol')
        grid_col.set(qn('w:w'), str(int(w_cm * 567)))
        tbl_grid.append(grid_col)

    for row in table.rows:
        for idx, cell in enumerate(row.cells):
            if idx >= len(widths_cm):
                continue
            cell.width = Cm(widths_cm[idx])
            tc_pr = cell._tc.get_or_add_tcPr()
            for old in list(tc_pr.findall(qn('w:tcW'))):
                tc_pr.remove(old)
            tc_w = OxmlElement('w:tcW')
            tc_w.set(qn('w:w'), str(int(widths_cm[idx] * 567)))
            tc_w.set(qn('w:type'), 'dxa')
            tc_pr.append(tc_w)


def add_placeholder(doc, label, caption):
    table = doc.add_table(rows=1, cols=1)
    set_fixed_table(table, [16.0], total_width_cm=16.0, align=WD_TABLE_ALIGNMENT.LEFT)
    cell = table.cell(0, 0)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    shade_cell(cell, 'EDEDED')
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_h = OxmlElement('w:trHeight')
    tc_h.set(qn('w:val'), '2200')
    table.rows[0]._tr.get_or_add_trPr().append(tc_h)
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(label)
    set_run_font(run, size=11, bold=True, color=(90, 90, 90))
    cp = doc.add_paragraph()
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cr = cp.add_run(caption)
    set_run_font(cr, size=9, italic=True)


def add_image_block(doc, image_path, caption):
    table = doc.add_table(rows=2, cols=1)
    set_fixed_table(table, [16.0], total_width_cm=16.0, align=WD_TABLE_ALIGNMENT.LEFT)
    cell = table.cell(0, 0)
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(str(image_path), width=Cm(15.7))
    caption_cell = table.cell(1, 0)
    cp = caption_cell.paragraphs[0]
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cr = cp.add_run(caption)
    set_run_font(cr, size=9, italic=True)


def set_cell_text(cell, title, lines=None, bullets=None):
    cell.text = ''
    p = cell.paragraphs[0]
    r = p.add_run(title)
    set_run_font(r, size=10.5, bold=True)
    if lines:
        for line in lines:
            p = cell.add_paragraph()
            p.paragraph_format.space_after = Pt(3)
            rr = p.add_run(line)
            set_run_font(rr, size=10)
    if bullets:
        for b in bullets:
            p = cell.add_paragraph()
            rr = p.add_run('• ' + b)
            set_run_font(rr, size=10)


def add_cover(doc):
    for text, size, bold in [
        ('KIERUNEK: INFORMATYKA', 12, True),
        ('', 11, False),
        ('Mikołaj Telus', 12, False),
        ('studia niestacjonarne', 12, False),
        ('nr albumu 46802', 12, False),
    ]:
        add_p(doc, text, align=WD_ALIGN_PARAGRAPH.CENTER, size=size, bold=bold)

    for _ in range(5):
        add_p(doc, '')

    add_p(doc, 'Rozproszona platforma do akwizycji, analizy i wizualizacji danych telemetrycznych z symulowanego środowiska IoT w czasie rzeczywistym', align=WD_ALIGN_PARAGRAPH.CENTER, size=16, bold=True)
    add_p(doc, 'Dokumentacja do projektu dyplomowego', align=WD_ALIGN_PARAGRAPH.CENTER, size=13)

    for _ in range(4):
        add_p(doc, '')

    add_p(doc, 'przygotowana pod kierunkiem', align=WD_ALIGN_PARAGRAPH.CENTER, size=12)
    add_p(doc, 'dra inż. [IMIĘ I NAZWISKO PROMOTORA]', align=WD_ALIGN_PARAGRAPH.CENTER, size=12)

    for _ in range(7):
        add_p(doc, '')
    add_p(doc, 'Warszawa, 2026', align=WD_ALIGN_PARAGRAPH.CENTER, size=12)
    doc.add_page_break()


def add_basic_info(doc):
    doc.add_heading('Podstawowe informacje (maks. 4 strony)', level=1)
    table = doc.add_table(rows=6, cols=2)
    table.style = 'Table Grid'
    set_fixed_table(table, [4.2, 11.8], total_width_cm=16.0, align=WD_TABLE_ALIGNMENT.LEFT)
    labels = [
        'Nazwa projektu',
        'Cel projektu',
        'Krótki opis projektu',
        'Analiza konkurencji',
        'Wykaz zastosowanych technologii',
        'Opis stosu technologicznego i uzasadnienie wybranych technologii',
    ]
    for i, label in enumerate(labels):
        left = table.cell(i, 0)
        right = table.cell(i, 1)
        shade_cell(left, 'D9EAF7')
        left.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.TOP
        set_cell_text(left, label)

    set_cell_text(table.cell(0, 1), '', [
        'Rozproszona platforma do akwizycji, analizy i wizualizacji danych telemetrycznych z symulowanego środowiska IoT w czasie rzeczywistym.'
    ])

    set_cell_text(table.cell(1, 1), '', [
        'Celem projektu jest stworzenie skalowalnego systemu informatycznego umożliwiającego zbieranie dużych wolumenów danych telemetrycznych z rozproszonych czujników Internetu Rzeczy. System ma pokazać pełną ścieżkę przetwarzania danych: od wygenerowania odczytu, przez broker zdarzeń, walidację, zapis w bazie szeregów czasowych, analizę anomalii, powiadomienia i wizualizację.',
        'Projekt rozwiązuje problem fragmentacji danych w środowiskach IoT. Zamiast analizować każdy czujnik osobno, platforma daje jeden punkt monitoringu: aktualny stan urządzeń, historię pomiarów, alerty oraz kondycję samego pipeline.'
    ], bullets=[
        'centralny monitoring czujników temperatury, wilgotności i ciśnienia,',
        'detekcja anomalii, np. przekroczenia progów lub nagłego odchylenia od średniej,',
        'powiadamianie administratora w przypadku zdarzeń wymagających reakcji,',
        'obsługa błędnych komunikatów przez retry i Dead Letter Queue,',
        'weryfikacja działania systemu przez dashboardy Grafana i metryki Prometheus.',
        'Zastosowanie symulatora eliminuje konieczność posiadania fizycznych urządzeń, a jednocześnie pozwala kontrolować scenariusze brzegowe: skok anomalii, awarię kanału notyfikacji, wadliwe zdarzenie Kafka i zwiększone obciążenie.'
    ])

    set_cell_text(table.cell(2, 1), '', [
        'System jest zrealizowany jako zestaw mikroserwisów komunikujących się asynchronicznie przez Apache Kafka. Funkcjonalnie projekt dzieli się na następujące obszary:',
        'Generowanie danych: iot-simulator emuluje flotę urządzeń IoT. Generuje realistyczne przebiegi temperatury, wilgotności i ciśnienia oraz okresowe anomalie potrzebne do testów.',
        'Ingestia i persystencja: telemetry-ingest-service odbiera zdarzenia TelemetryEvent, waliduje je, zapisuje pomiary do TimescaleDB i aktualizuje bieżący stan urządzeń w Redis.',
        'Detekcja anomalii: alert-detection-service analizuje ten sam strumień raw-telemetry w osobnej grupie konsumentów. Wykorzystuje strategie progowe i średnią kroczącą, a następnie publikuje jeden czytelny alert dla jednego zdarzenia.',
        'Powiadamianie: notification-service konsumuje topic alerts i dostarcza komunikaty przez kanały email/webhook. Mechanizm idempotencji ogranicza powielanie powiadomień.',
        'Wizualizacja i obserwowalność: Grafana pokazuje trendy czujników, historię alertów, aktywne alerty, throughput oraz metryki Prometheus opisujące kondycję pipeline.'
    ])

    set_cell_text(table.cell(3, 1), '', [
        'Porównano projekt z rozwiązaniami gotowymi oraz chmurowymi. Celem nie jest zbudowanie platformy o zakresie komercyjnych produktów, lecz zaprojektowanie systemu, w którym kluczowe mechanizmy są jawne, możliwe do uruchomienia lokalnie i możliwe do obrony od strony inżynierskiej.',
        'ThingsBoard jest rozbudowaną platformą open-source z gotowymi widgetami, regułami i integracjami protokołów IoT. Jej wadą w kontekście pracy dyplomowej jest wysoka złożoność i fakt, że duża część logiki działa jako gotowy silnik reguł, trudniejszy do zaprezentowania jako własna implementacja.',
        'AWS IoT Core i Azure IoT Hub oferują automatyczne skalowanie, integracje chmurowe i obsługę milionów urządzeń. Jednocześnie wprowadzają koszty, vendor lock-in oraz ukrywają szczegóły kolejkowania, retry, DLQ i skalowania w usługach zarządzanych.',
        'Home Assistant dobrze sprawdza się w automatyce domowej, ale jest skoncentrowany na integracji urządzeń i automatyzacjach użytkownika, a nie na pokazaniu strumieniowego pipeline danych, obserwowalności i odporności mikroserwisów.',
        'Projektowane rozwiązanie daje pełną kontrolę nad przepływem zdarzeń, działa lokalnie na Dockerze i pozwala demonstracyjnie pokazać błędne zdarzenia, retry, DLT, deduplikację alertów oraz metryki biznesowe.'
    ])

    set_cell_text(table.cell(4, 1), '', bullets=[
        'Java 21 i Spring Boot 3.2 - implementacja mikroserwisów.',
        'Spring Kafka - produkcja i konsumpcja zdarzeń Kafka.',
        'Apache Kafka - broker zdarzeń i buforowanie strumienia telemetrycznego.',
        'TimescaleDB/PostgreSQL - zapis danych szeregów czasowych i historii alertów.',
        'Redis - cache stanu urządzeń, aktywne alerty, deduplikacja alertów i notyfikacji.',
        'Micrometer, Spring Boot Actuator i Prometheus - metryki aplikacyjne oraz techniczne.',
        'Grafana - dashboard telemetryczny i dashboard obserwowalności.',
        'Docker Compose - lokalne środowisko uruchomieniowe.',
        'Helm i opcjonalnie KEDA - artefakty wdrożeniowe Kubernetes.',
        'GitHub Actions - minimalny pipeline CI: build i testy.'
    ])

    set_cell_text(table.cell(5, 1), '', [
        'System oparty jest na architekturze sterowanej zdarzeniami. Java 21 i Spring Boot stanowią warstwę aplikacyjną mikroserwisów. Spring Kafka integruje aplikacje z brokerem Kafka, Spring Data Redis obsługuje cache i deduplikację, a Spring Data/JDBC/JPA wspiera zapis danych w bazie.',
        'Apache Kafka pełni rolę centralnego brokera komunikatów. Jest szczególnie istotna w systemach IoT, ponieważ dane napływają ciągle i mogą pojawiać się piki obciążenia. Kafka oddziela producenta od konsumentów, pozwala buforować zdarzenia i skalować niezależnie serwisy w ramach consumer group.',
        'TimescaleDB została wybrana jako baza danych szeregów czasowych, ponieważ wspiera efektywne zapytania po czasie, agregacje typu time_bucket oraz naturalną integrację z Grafaną przez datasource PostgreSQL. Redis przechowuje ostatni stan urządzenia, zbiór aktywnych alertów oraz klucze deduplikacyjne z TTL.',
        'Micrometer, Actuator i Prometheus umożliwiają pomiar zachowania aplikacji, a Grafana łączy widok biznesowy z technicznym: dane telemetryczne, alerty, health usług, błędy DLQ i wyniki notyfikacji. Docker Compose jest środowiskiem pokazowym, natomiast Helm i KEDA stanowią artefakty wdrożeniowe dla Kubernetes.'
    ])


def add_key_topics(doc):
    doc.add_heading('Kluczowe zagadnienia związane z realizacją projektu (3-5 stron)', level=1)
    add_p(doc, 'W tej części opisano najważniejsze decyzje projektowe i implementacyjne, które mają wpływ na działanie systemu. Nacisk położono na przepływ zdarzeń, odporność pipeline, jakość alertów oraz obserwowalność, ponieważ to one odróżniają projekt od prostej aplikacji CRUD lub statycznego dashboardu.')

    add_h2(doc, 'Architektura mikroserwisowa i przepływ zdarzeń')
    add_p(doc, 'System działa w architekturze event-driven. Symulator publikuje dane telemetryczne do topicu Kafka raw-telemetry. Topic ten jest konsumowany przez dwa niezależne serwisy w osobnych consumer group: ingest-service i alert-detection-service. Dzięki temu zapis danych oraz analiza alertów nie blokują się nawzajem i mogą być skalowane niezależnie. Alerty trafiają do topicu alerts, z którego korzysta notification-service.')
    add_image_block(doc, DIAGRAM_PNG, 'Rysunek 1. Diagram przepływu danych w architekturze event-driven')
    add_p(doc, 'Najważniejsze cechy architektury:')
    for item in [
        'producent danych nie zna konsumentów i publikuje wyłącznie zdarzenia do Kafka,',
        'ingest i detekcja alertów konsumują ten sam topic w osobnych consumer group,',
        'każdy etap może być skalowany niezależnie bez zmiany kontraktu zdarzeń,',
        'błędne komunikaty są izolowane w topicach DLT zamiast blokować przetwarzanie.',
    ]:
        add_bullet(doc, item)

    add_h2(doc, 'Kontrakty zdarzeń i jawne granice systemu')
    add_p(doc, 'Kontrakty między mikroserwisami zostały umieszczone w module common. Nie zmieniano formatu TelemetryEvent oraz Alert po dodaniu mechanizmów niezawodności, dzięki czemu kolejne funkcje nie wymagały migracji między serwisami. Jawnie zdefiniowane są również nazwy topiców Kafka, w tym topiki DLT.')
    add_code_block(doc, '''public record TelemetryEvent(
    String deviceId,
    String metricType,
    double value,
    Instant timestamp,
    String unit
) {}

public record Alert(
    String deviceId,
    AlertSeverity severity,
    String message,
    Instant timestamp,
    String metricType,
    double value
) {}''', 'Listing 1. Uproszczony kontrakt zdarzeń telemetrycznych i alertów')
    add_p(doc, 'Takie wydzielenie kontraktów ogranicza ryzyko niespójności między usługami. Zmiana formatu zdarzenia wymagałaby świadomej aktualizacji modułu common i wszystkich serwisów zależnych, zamiast przypadkowej zmiany lokalnego DTO w jednym mikroserwisie.')

    add_h2(doc, 'Ingestia, walidacja i zapis danych telemetrycznych')
    add_p(doc, 'Telemetry-ingest-service konsumuje dane wsadowo, waliduje każde zdarzenie, zapisuje poprawne rekordy do TimescaleDB oraz aktualizuje bieżący stan urządzenia w Redis pod kluczem device:state:{deviceId}. Niepoprawne zdarzenia, np. bez identyfikatora urządzenia, bez timestampu albo z wartością NaN/Infinity, nie zatrzymują konsumenta. Są kierowane do raw-telemetry-dlt, a metryka błędu jest zwiększana.')
    add_p(doc, 'Walidacja obejmuje:')
    for item in [
        'sprawdzenie, czy payload nie jest pusty,',
        'weryfikację obecności deviceId, metricType i timestamp,',
        'odrzucenie wartości NaN oraz Infinity,',
        'przekierowanie niepoprawnego zdarzenia do raw-telemetry-dlt.',
    ]:
        add_bullet(doc, item)
    add_code_block(doc, '''if (isValid(event)) {
    validEvents.add(event);
} else {
    routeToDlt(event, "Invalid telemetry payload");
}

persistenceService.saveBatch(validEvents);
validEvents.forEach(deviceStateService::updateState);
Counter.builder("telemetry_ingested").register(meterRegistry)
       .increment(validEvents.size());''', 'Listing 2. Walidacja zdarzeń i metryka ingestii')

    add_h2(doc, 'Detekcja anomalii i zasada 1 zdarzenie = 1 alert')
    add_p(doc, 'Alert-detection-service analizuje każde zdarzenie przy użyciu strategii progowej oraz strategii średniej kroczącej. Wcześniej pojedynczy pomiar mógł generować więcej niż jeden alert, co utrudniało interpretację tabeli alertów. Obecnie wyniki strategii są łączone w jeden alert o najwyższej istotności, a pole message zawiera czytelny powód detekcji. Dzięki temu użytkownik widzi jeden rekord alertowy dla jednego zdarzenia telemetrycznego.')
    add_p(doc, 'Zastosowane podejście ma trzy praktyczne skutki:')
    for item in [
        'dashboard alertów jest czytelniejszy, bo jeden pomiar nie zalewa tabeli kilkoma wpisami,',
        'severity jest wyznaczane na podstawie najsilniejszego sygnału detekcji,',
        'reason w komunikacie alertu wyjaśnia, czy zadziałał próg, średnia krocząca, czy oba mechanizmy.',
    ]:
        add_bullet(doc, item)
    add_code_block(doc, '''Alert mergedAlert = mergeAlerts(event, strategyAlerts);
activeAlertStateService.markActive(mergedAlert);

if (!alertDedupService.shouldProcess(mergedAlert)) {
    return;
}

kafkaTemplate.send(KafkaTopics.ALERTS, mergedAlert.deviceId(), mergedAlert);''', 'Listing 3. Połączenie wielu sygnałów detekcji w jeden alert')

    add_p(doc, 'Redis przechowuje również zbiór aktywnych alertów alerts:active. Gdy kolejny pomiar wraca do normy, alert dla pary deviceId:metricType jest usuwany ze zbioru aktywnych alertów. Pozwala to pokazać nie tylko historię zdarzeń, ale też aktualny stan systemu.')

    add_h2(doc, 'Odporność pipeline: retry, DLQ, deduplikacja i idempotencja')
    add_p(doc, 'W każdym krytycznym konsumerze zastosowano obsługę błędów Kafka opartą na DefaultErrorHandler i DeadLetterPublishingRecoverer. Po nieudanych próbach przetworzenia wiadomość trafia do odpowiedniego topicu DLT. Dzięki temu pojedynczy błędny komunikat nie blokuje całej partycji i nie powoduje awarii mikroserwisu.')
    add_p(doc, 'Deduplikacja alertów ogranicza tzw. alert storm. Dla kombinacji deviceId, metricType i severity tworzony jest fingerprint przechowywany w Redis jako alert:dedup:{fingerprint}. Operacja SETNX z TTL powoduje, że w krótkim oknie czasowym publikowany jest tylko pierwszy alert danego typu. Notification-service stosuje analogiczny mechanizm notification:dedup:{fingerprint}, aby nie wysyłać wielokrotnie tego samego powiadomienia.')
    add_p(doc, 'Mechanizmy odporności w projekcie:')
    for item in [
        'retry z krótkim backoffem dla błędów chwilowych,',
        'Dead Letter Topic dla danych, których nie da się poprawnie obsłużyć,',
        'metryka kafka_consume_errors_total jako widoczny sygnał problemów w pipeline,',
        'deduplikacja alertów i notyfikacji przez Redis SETNX z TTL.',
    ]:
        add_bullet(doc, item)
    add_code_block(doc, '''String fingerprint = alert.deviceId() + ":" + alert.metricType() + ":" + alert.severity();
String key = "alert:dedup:" + fingerprint;
redisTemplate.opsForValue()
    .setIfAbsent(key, "1", Duration.ofSeconds(dedupWindowSeconds));''', 'Listing 4. Deduplikacja alertów w Redis')
    add_code_block(doc, '''@Bean
DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
        kafkaTemplate,
        (record, exception) -> new TopicPartition(resolveDltTopic(record.topic()), record.partition())
    );

    return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
}

private String resolveDltTopic(String sourceTopic) {
    return switch (sourceTopic) {
        case KafkaTopics.RAW_TELEMETRY -> KafkaTopics.RAW_TELEMETRY_DLT;
        case KafkaTopics.ALERTS -> KafkaTopics.ALERTS_DLT;
        default -> sourceTopic + "-dlt";
    };
}''', 'Listing 5. Konfiguracja obsługi błędów Kafka i przekierowania wiadomości do DLT')

    add_h2(doc, 'Obserwowalność techniczna i biznesowa')
    add_p(doc, 'Każdy mikroserwis udostępnia endpointy /actuator/health oraz /actuator/prometheus. Prometheus scrapeuje kontenery, a Grafana prezentuje metryki obok danych telemetrycznych. Metryki aplikacyjne opisują najważniejsze zachowania systemu: liczbę przyjętych zdarzeń, wygenerowane alerty, wyniki notyfikacji oraz błędy konsumpcji.')
    for metric in [
        'telemetry_ingested_total - liczba poprawnie zapisanych zdarzeń telemetrycznych.',
        'alerts_generated_total{severity,metric} - liczba alertów według istotności i typu metryki.',
        'notifications_sent_total{channel,status} - wynik wysyłki powiadomień według kanału.',
        'kafka_consume_errors_total{service} - liczba błędów konsumpcji i zdarzeń skierowanych do DLT.'
    ]:
        add_bullet(doc, metric)
    add_p(doc, 'Dashboard obserwowalności pokazuje stan targetów Prometheus, czas scrapeowania, throughput ingestii, błędy Kafka/DLQ, wyniki notyfikacji, użycie heap JVM oraz podstawowe requesty HTTP do endpointów Actuator. Dashboard telemetryczny pokazuje wartości czujników, aktywne alerty, historię alertów i liczbę rekordów telemetrycznych.')

    add_h2(doc, 'Uruchamianie, testy i scenariusze demonstracyjne')
    add_p(doc, 'Projekt można uruchomić lokalnie jednym zestawem komend z Docker Compose. Repozytorium zawiera również skrypty smoke-check i verify-observability, które sprawdzają, czy kontenery działają, Prometheus zbiera metryki i dashboardy mają źródła danych. Testy jednostkowe i integracyjne obejmują m.in. detekcję alertów, deduplikację, walidację zdarzeń i zachowanie konsumentów.')
    add_p(doc, 'Scenariusze przygotowane do obrony:')
    for item in [
        'normalna praca: stabilny throughput i aktualne dane na dashboardach,',
        'skok anomalii: wygenerowanie alertu z czytelnym powodem,',
        'wadliwy event: przekierowanie do raw-telemetry-dlt bez zatrzymania konsumenta,',
        'awaria kanału notyfikacji: wzrost metryk failure przy zachowaniu działania pozostałych usług.',
    ]:
        add_bullet(doc, item)
    add_code_block(doc, '''docker compose -f docker-compose.app.yml up --build
./scripts/smoke-check.sh docker-compose.app.yml
./scripts/verify-observability.sh
./mvnw test''', 'Listing 6. Podstawowe komendy uruchomienia i weryfikacji')
    add_p(doc, 'Do prezentacji przygotowano cztery scenariusze: normalna praca systemu, skok anomalii, wadliwe zdarzenie trafiające do DLT oraz awaria kanału notyfikacji. Scenariusze są opisane w docs/demo-scenarios.md i wspierane przez skrypty w katalogu scripts.')

    add_h2(doc, 'Artefakty wdrożeniowe')
    add_p(doc, 'Każdy mikroserwis ma własny Dockerfile. docker-compose.app.yml uruchamia pełen stack aplikacyjny wraz z infrastrukturą: Kafka, TimescaleDB, Redis, Grafana, Prometheus i MailHog. Dodatkowo repozytorium zawiera chart Helm helm/iot-platform z parametryzowanymi deploymentami, service, configmapami oraz opcjonalnymi ScaledObject KEDA dla serwisów przetwarzających strumień. CI w GitHub Actions buduje projekt i uruchamia testy Maven.')


def add_screenshots(doc):
    doc.add_heading('Zrzuty ekranu, wizualizacje, itp. (opcjonalne – maks. 5 stron)', level=1)
    add_p(doc, 'Poniższe zrzuty ekranu pochodzą z lokalnego środowiska demonstracyjnego uruchomionego przez docker-compose.app.yml. Pokazują zarówno widok biznesowy danych telemetrycznych, jak i techniczne elementy obserwowalności oraz potwierdzenie działania kanału powiadomień.')

    screenshots = [
        (
            Path('output/doc/assets/1.png'),
            'Rysunek 2. Dashboard telemetryczny: przebieg temperatury w czasie oraz zagregowana liczba alertów według poziomu istotności.'
        ),
        (
            Path('output/doc/assets/2 humidity.png'),
            'Rysunek 3. Dashboard telemetryczny: przebieg wilgotności oraz tempo generowania alertów w podziale na poziomy istotności.'
        ),
        (
            Path('output/doc/assets/telemetry summary.png'),
            'Rysunek 4. Dashboard telemetryczny: przebieg ciśnienia, throughput ingestii, aktywne alerty, liczba rekordów oraz ostatnie alerty.'
        ),
        (
            Path('output/doc/assets/alerts reasons.png'),
            'Rysunek 5. Widok diagnostyczny: status urządzeń, referencja reguł alertów oraz wyjaśnienie powodów ostatnich alertów.'
        ),
        (
            Path('output/doc/assets/PROMETHEUS TARGET.png'),
            'Rysunek 6. Dashboard obserwowalności: stan targetów Prometheus, czas scrapowania, throughput oraz alerty wygenerowane przez serwisy.'
        ),
        (
            Path('output/doc/assets/MAILHOG.png'),
            'Rysunek 7. MailHog: przykładowe powiadomienie email wygenerowane przez notification-service dla alertu IoT.'
        ),
        (
            Path('output/doc/assets/DLQ.png'),
            'Rysunek 8. Panel DLQ: błędy konsumpcji Kafka widoczne po uruchomieniu scenariusza z niepoprawnym zdarzeniem.'
        ),
    ]

    for path, caption in screenshots:
        if path.exists():
            add_image_block(doc, path, caption)
        else:
            add_placeholder(doc, f'[BRAK PLIKU: {path}]', caption)


def add_conclusions(doc):
    doc.add_heading('Wnioski i perspektywy rozwoju (maksymalnie 1 strona)', level=1)
    add_p(doc, 'Zrealizowany projekt pokazuje kompletny przepływ danych w systemie IoT: generowanie telemetryki, przetwarzanie strumieniowe, zapis danych szeregów czasowych, detekcję alertów, powiadomienia oraz obserwowalność. Najważniejszą wartością projektu jest nie sam dashboard, lecz połączenie kilku cech typowych dla systemów produkcyjnych: asynchronicznej komunikacji, odporności na błędne zdarzenia, DLQ, deduplikacji, metryk aplikacyjnych i lokalnego środowiska uruchomieniowego.')
    add_p(doc, 'W toku prac szczególnie istotne było doprowadzenie do spójności między dokumentacją a kodem. Mechanizmy opisane w projekcie są widoczne w repozytorium i możliwe do pokazania w scenariuszach demonstracyjnych. System można uruchomić lokalnie, a jego stan można weryfikować przez Grafanę, Prometheus, MailHog oraz skrypty smoke-check.')
    add_p(doc, 'Dalszy rozwój może obejmować panel administracyjny pozwalający zarządzać czujnikami, progami alertów i parametrami symulatora. Naturalnym kierunkiem jest także dodanie autoryzacji użytkowników, audytu zmian konfiguracji, bardziej zaawansowanych algorytmów detekcji anomalii oraz testów obciążeniowych z automatycznie generowanym raportem. W środowisku produkcyjnym warto rozbudować deployment Kubernetes o sekrety, limity zasobów, alerting Prometheus Alertmanager oraz strategię backupu TimescaleDB.')


def add_bibliography(doc):
    doc.add_heading('Bibliografia/źródła', level=1)
    sources = [
        'Spring Boot Reference Documentation, https://docs.spring.io/spring-boot/',
        'Spring for Apache Kafka Documentation, https://docs.spring.io/spring-kafka/reference/',
        'Apache Kafka Documentation, https://kafka.apache.org/documentation/',
        'TimescaleDB Documentation, https://docs.timescale.com/',
        'PostgreSQL Documentation, https://www.postgresql.org/docs/',
        'Redis Documentation, https://redis.io/docs/latest/',
        'Micrometer Documentation, https://docs.micrometer.io/',
        'Prometheus Documentation, https://prometheus.io/docs/',
        'Grafana Documentation, https://grafana.com/docs/',
        'Docker Documentation, https://docs.docker.com/',
        'Helm Documentation, https://helm.sh/docs/',
        'KEDA Documentation, https://keda.sh/docs/',
        'Dokumentacja własna projektu: README.md, docs/demo-scenarios.md, docs/benchmark.md oraz kod źródłowy repozytorium iot-telemetry-platform.'
    ]
    for source in sources:
        add_number(doc, source)


SERVICE_TERMS = [
    'telemetry-ingest-service',
    'alert-detection-service',
    'notification-service',
    'iot-simulator',
    'ingest-service',
    'Apache Kafka',
    'TimescaleDB',
    'PostgreSQL',
    'Redis',
    'Grafana',
    'Prometheus',
    'MailHog',
    'Docker Compose',
    'Dockerfile',
    'Kubernetes',
    'Spring Boot',
    'Spring Kafka',
    'Spring Data Redis',
    'Micrometer',
    'Actuator',
    'Helm',
    'KEDA',
    'Liquibase',
    'JPA',
    'JDBC',
]

ITALIC_TECH_TERMS = [
    'TelemetryEvent',
    'Alert',
    'Dead Letter Queue',
    'Dead Letter Topics',
    'DLQ',
    'DLT',
    'raw-telemetry-dlt',
    'alerts-dlt',
    'raw-telemetry',
    'alerts',
    'device:state:{deviceId}',
    'device:state:{id}',
    'alerts:active',
    'alert:dedup:{fingerprint}',
    'notification:dedup:{fingerprint}',
    'SETNX',
    'TTL',
    'time_bucket',
    'consumer group',
    'consumer groups',
    'event-driven',
    'webhook',
    'smoke-check',
    'verify-observability',
    'telemetry_ingested_total',
    'alerts_generated_total',
    'notifications_sent_total',
    'kafka_consume_errors_total',
    '/actuator/health',
    '/actuator/prometheus',
    'docs/demo-scenarios.md',
    'docs/benchmark.md',
    'README.md',
    'docker-compose.app.yml',
    'helm/iot-platform',
]


TECH_TERM_STYLES = {term: 'bold' for term in SERVICE_TERMS}
TECH_TERM_STYLES.update({term: 'italic' for term in ITALIC_TECH_TERMS})
TECH_TERM_PATTERN = re.compile(
    '(' + '|'.join(re.escape(term) for term in sorted(TECH_TERM_STYLES, key=len, reverse=True)) + ')'
)


def copy_run_style(source, target):
    target.bold = source.bold
    target.italic = source.italic
    target.underline = source.underline
    target.font.name = source.font.name
    if source.font.name:
        target._element.rPr.rFonts.set(qn('w:eastAsia'), source.font.name)
    target.font.size = source.font.size
    if source.font.color and source.font.color.rgb:
        target.font.color.rgb = source.font.color.rgb


def emphasize_paragraph_terms(paragraph):
    original_runs = list(paragraph.runs)
    if not original_runs:
        return

    rebuilt = []
    changed = False
    for run in original_runs:
        text = run.text
        if not text:
            rebuilt.append((run, text, None))
            continue
        if run.font.name == 'Consolas':
            rebuilt.append((run, text, None))
            continue
        parts = TECH_TERM_PATTERN.split(text)
        if len(parts) == 1:
            rebuilt.append((run, text, None))
            continue
        changed = True
        for part in parts:
            if not part:
                continue
            rebuilt.append((run, part, TECH_TERM_STYLES.get(part)))

    if not changed:
        return

    for run in original_runs:
        run._element.getparent().remove(run._element)

    for source, text, style in rebuilt:
        new_run = paragraph.add_run(text)
        copy_run_style(source, new_run)
        if style == 'bold':
            new_run.bold = True
            new_run.italic = source.italic
        elif style == 'italic':
            new_run.italic = True


def emphasize_technical_terms(doc):
    for paragraph in doc.paragraphs:
        emphasize_paragraph_terms(paragraph)
    for table in doc.tables:
        for row in table.rows:
            for cell in row.cells:
                for paragraph in cell.paragraphs:
                    emphasize_paragraph_terms(paragraph)


def main():
    if not TEMPLATE.exists():
        raise FileNotFoundError(TEMPLATE)
    render_graphviz_diagram()
    doc = Document(str(TEMPLATE))
    clear_document(doc)
    set_margins(doc)
    add_cover(doc)
    add_basic_info(doc)
    add_key_topics(doc)
    add_screenshots(doc)
    add_conclusions(doc)
    add_bibliography(doc)
    emphasize_technical_terms(doc)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(OUTPUT))
    print(OUTPUT)


if __name__ == '__main__':
    main()
