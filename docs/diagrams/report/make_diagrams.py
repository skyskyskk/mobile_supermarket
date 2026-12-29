from pathlib import Path
from html import escape
import subprocess
import sys

OUT = Path(r"E:/My_Code/mobile_supermarket/docs/diagrams/report")
OUT.mkdir(parents=True, exist_ok=True)
FONT = "Microsoft YaHei, SimHei, Arial, sans-serif"

INK = "#1F2A37"
BLUE = "#1F3A5F"
LINE = "#2C4A6B"
MUTED = "#556575"
HEAD_FILL = "#DCE6F0"
CARD_FILL = "#F7F9FB"
SOFT_FILL = "#EEF3F8"
PAPER = "#FFFFFF"


def esc(value):
    return escape(str(value), quote=True)


def txt(x, y, s, size=18, fill=INK, weight="normal", anchor="start", style="normal"):
    return (f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" '
            f'fill="{fill}" font-weight="{weight}" text-anchor="{anchor}" '
            f'font-style="{style}">{esc(s)}</text>')


def rect(x, y, w, h, fill=PAPER, stroke=LINE, sw=2):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>'


def line(x1, y1, x2, y2, stroke=LINE, sw=2, dash=None, marker_start=None, marker_end=None):
    extra = ""
    if dash:
        extra += f' stroke-dasharray="{dash}"'
    if marker_start:
        extra += f' marker-start="url(#{marker_start})"'
    if marker_end:
        extra += f' marker-end="url(#{marker_end})"'
    return f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" stroke-width="{sw}"{extra}/>'


def path(d, stroke=LINE, sw=2, fill="none", dash=None, marker_start=None, marker_end=None):
    extra = ""
    if dash:
        extra += f' stroke-dasharray="{dash}"'
    if marker_start:
        extra += f' marker-start="url(#{marker_start})"'
    if marker_end:
        extra += f' marker-end="url(#{marker_end})"'
    return f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{extra}/>'


def svg_doc(w, h, body):
    defs = f'''<defs>
  <marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse">
    <path d="M 0 0 L 10 5 L 0 10 z" fill="{LINE}"/>
  </marker>
  <marker id="arrowInk" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse">
    <path d="M 0 0 L 10 5 L 0 10 z" fill="{INK}"/>
  </marker>
  <marker id="hollow" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse">
    <path d="M 1 1 L 11 6 L 1 11 z" fill="{PAPER}" stroke="{LINE}" stroke-width="1.8"/>
  </marker>
  <marker id="diamond" viewBox="0 0 14 10" refX="1" refY="5" markerWidth="14" markerHeight="10" orient="auto-start-reverse">
    <path d="M 1 5 L 7 1 L 13 5 L 7 9 z" fill="{LINE}"/>
  </marker>
</defs>'''
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
            f'{defs}<rect width="{w}" height="{h}" fill="{PAPER}"/>{body}</svg>')


def save(name, w, h, body, scale=2):
    svg = svg_doc(w, h, body)
    svg_path = OUT / f"{name}.svg"
    html_path = OUT / f"{name}.html"
    png_path = OUT / f"{name}.png"
    svg_path.write_text(svg, encoding="utf-8")
    html_path.write_text(
        '<!doctype html><html><head><meta charset="utf-8">'
        '<style>html,body{margin:0;padding:0;background:#fff;}svg{display:block;}</style>'
        f'</head><body>{svg}</body></html>', encoding="utf-8")
    cmd = [
        r"C:/Program Files/Google/Chrome/Application/chrome.exe",
        "--headless=new", "--disable-gpu", "--hide-scrollbars", "--no-sandbox",
        f"--window-size={w},{h}", f"--force-device-scale-factor={scale}",
        f"--screenshot={png_path}", html_path.as_uri()
    ]
    proc = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if proc.returncode != 0 or not png_path.exists():
        print(proc.stdout)
        raise SystemExit(f"render failed: {name}")
    print(f"{name}: {w}x{h} -> {png_path.stat().st_size // 1024} KB")


# ---------------------------------------------------------------- Figure 1
def fig1():
    W, H = 1700, 950
    b = []
    # root and bus
    rx, ry, rw, rh = 650, 30, 400, 62
    b.append(rect(rx, ry, rw, rh, fill=BLUE, stroke=BLUE))
    b.append(txt(rx + rw / 2, ry + 39, "YummyBox 自选超市 APP", 24, PAPER, "bold", "middle"))
    b.append(line(850, ry + rh, 850, 120, sw=2))
    b.append(line(300, 120, 1420, 120, sw=2))

    def branch(cx, title, cards, header_y=145):
        x = cx - 170
        b.append(line(cx, 120, cx, header_y, sw=2))
        b.append(rect(x, header_y, 340, 52, fill=HEAD_FILL, stroke=LINE))
        b.append(txt(cx, header_y + 34, title, 23, BLUE, "bold", "middle"))
        top = header_y + 52
        trunk_x = x + 22
        b.append(line(trunk_x, top, trunk_x, 0, sw=0))  # placeholder removed below
        b.pop()
        y = top + 24
        centers = []
        for title2, leaves in cards:
            h = 40 + len(leaves) * 27 + 10
            centers.append(y + h / 2)
            cx0 = x + 38
            w0 = 302
            b.append(rect(cx0, y, w0, h, fill=CARD_FILL, stroke=LINE, sw=1.8))
            b.append(txt(cx0 + 14, y + 29, title2, 20, BLUE, "bold"))
            for i, leaf in enumerate(leaves):
                b.append(txt(cx0 + 14, y + 53 + i * 25, leaf, 16, INK))
            b.append(line(trunk_x, y + h / 2, cx0, y + h / 2, sw=1.8))
            y += h + 14
        b.append(line(trunk_x, top, trunk_x, centers[-1], sw=2))

    branch(300, "用户端（普通用户）", [
        ("首页", ["轮播推荐、人气零食网格", "加购、积分入口、购物车角标"]),
        ("分类", ["分类筛选、网格/列表切换"]),
        ("购物车", ["数量增减、删除、下架提示", "现金合计、预计积分、去支付"]),
        ("积分兑换", ["积分余额、可兑换商品", "兑换数量、按件扣减积分"]),
        ("确认订单", ["选择收货地址、混合结算", "模拟支付 / 确认兑换"]),
        ("我的", ["资料、积分、地址簿", "我的订单、催发货、退出登录"]),
    ])
    branch(860, "管理员端", [
        ("店铺看板", ["待发货订单数", "上架商品、已支付、实收合计"]),
        ("商品管理", ["新增、编辑、上下架", "相册选图、库存、基准积分"]),
        ("订单管理", ["全部订单、订单详情", "催发货提醒、标记发货"]),
        ("我的", ["账号资料与编辑", "退出登录"]),
    ])
    branch(1420, "公共支撑", [
        ("账号与权限", ["注册/登录、PBKDF2 校验", "管理员判定、ownerId 隔离"]),
        ("本地持久化", ["Room market.db（版本 5）", "事务、幂等、1→5 迁移"]),
        ("规则与一致性", ["整单取整、基准×10", "库存共享、失败回滚"]),
        ("图片与展示", ["相册复制、采样解码", "失败回退默认插画"]),
    ])
    # cover the bus joints cleanly
    save("fig1-functions", W, H, "".join(b))



def uml_class(x, y, w, name, attrs=(), methods=(), stereotype=None, fill=PAPER, head_fill=HEAD_FILL, line_h=24):
    b = []
    head_h = 44 + (22 if stereotype else 0)
    attr_h = 12 + max(1, len(attrs)) * line_h + (4 if attrs else -line_h + 6)
    attr_h = 12 + len(attrs) * line_h + 6 if attrs else 18
    meth_h = 12 + len(methods) * line_h + 6 if methods else 18
    h = head_h + attr_h + meth_h
    b.append(rect(x, y, w, h, fill=fill, stroke=LINE, sw=2))
    if stereotype:
        b.append(txt(x + w / 2, y + 22, stereotype, 15, MUTED, "normal", "middle"))
        b.append(txt(x + w / 2, y + 44, name, 21, BLUE, "bold", "middle"))
    else:
        b.append(txt(x + w / 2, y + 29, name, 21, BLUE, "bold", "middle"))
    y1 = y + head_h
    b.append(line(x, y1, x + w, y1, sw=1.5))
    y2 = y1 + attr_h
    b.append(line(x, y2, x + w, y2, sw=1.5))
    for i, a in enumerate(attrs):
        b.append(txt(x + 12, y1 + 26 + i * line_h, a, 17, INK))
    for i, m in enumerate(methods):
        b.append(txt(x + 12, y2 + 26 + i * line_h, m, 17, INK))
    return "".join(b), h


def fig2():
    W, H = 1780, 1080
    b = []
    # classes
    prod, _ = uml_class(40, 40, 290, "Product", [
        "-id: Int", "-name: String", "-note: String", "-cents: Int",
        "-category: String", "-basePoints: Int", "-stock: Int",
        "-listed: Boolean", "-imageUrl: String",
        "+points: Int  {basePoints × 10}"
    ])
    b.append(prod)
    state, _ = uml_class(410, 40, 310, "ShoppingState", [
        "-addresses: List<SavedAddress>", "-cart: Map<Int, Int>",
        "-products: List<Product>", "-orders: List<MarketOrder>", "-points: Long"
    ])
    b.append(state)
    saved, _ = uml_class(800, 40, 240, "SavedAddress", ["-id: Int", "-delivery: Delivery"])
    b.append(saved)
    acct, _ = uml_class(1140, 40, 280, "Account", [
        "-id: Int", "-username: String", "-admin: Boolean", "-profile: ProfileInfo"
    ])
    b.append(acct)
    prof, _ = uml_class(1470, 40, 230, "ProfileInfo", ["-nickname: String", "-name: String", "-phone: String"])
    b.append(prof)

    orderline, _ = uml_class(40, 430, 290, "OrderLine", [
        "-productId: Int", "-name: String", "-quantity: Int",
        "-unitCents: Int", "-unitPoints: Int"
    ])
    b.append(orderline)
    order, _ = uml_class(420, 420, 350, "MarketOrder", [
        "-id: Int", "-lines: List<OrderLine>", "-delivery: Delivery",
        "-cashCents: Long", "-pointsSpent: Long", "-pointsEarned: Long",
        "-shipped: Boolean", "-reminded: Boolean", "-reminderRead: Boolean",
        "-createdAt: Long", "-shippedAt: Long?"
    ])
    b.append(order)
    delivery, _ = uml_class(850, 430, 200, "Delivery", ["-name: String", "-phone: String", "-address: String"])
    b.append(delivery)

    req, _ = uml_class(1080, 280, 350, "CheckoutRequest", [
        "-requestId: String", "-addressId: Int", "-cash: Map<Int, Int>",
        "-redeemed: Map<Int, Int>", "-confirmedPrices: Map<Int, Int>",
        "-confirmedPoints: Map<Int, Int>"
    ])
    b.append(req)
    result, _ = uml_class(1450, 280, 290, "CheckoutResult", [],
                          ["Success(orderId: Int)", "Rejected(reason: CheckoutError)"], stereotype="<<sealed>>")
    b.append(result)
    err, _ = uml_class(1450, 470, 290, "CheckoutError", [],
                       ["EMPTY", "ADDRESS", "CHANGED", "UNAVAILABLE", "STOCK", "POINTS"],
                       stereotype="<<enumeration>>")
    b.append(err)
    settle, _ = uml_class(1080, 560, 280, "Settlement", [
        "-lines: List<OrderLine>", "-cashCents: Long", "-spent: Long", "-earned: Long"
    ])
    b.append(settle)

    # associations
    b.append(line(330, 105, 410, 105, sw=1.8))
    b.append(txt(370, 95, "0..*", 15, MUTED, anchor="middle"))
    b.append(txt(370, 134, "products", 15, MUTED, anchor="middle"))

    b.append(line(720, 100, 800, 100, sw=1.8))
    b.append(txt(760, 90, "0..*", 15, MUTED, anchor="middle"))
    b.append(txt(760, 128, "addresses", 15, MUTED, anchor="middle"))

    b.append(line(565, 222, 565, 420, sw=1.8))
    b.append(txt(578, 300, "orders", 15, MUTED))
    b.append(txt(578, 324, "0..*", 15, MUTED))

    b.append(line(1420, 118, 1470, 118, sw=1.8))
    b.append(txt(1445, 108, "1", 15, MUTED, anchor="middle"))

    # composition diamond at owner side
    b.append(line(420, 520, 330, 520, sw=1.8, marker_start="diamond"))
    b.append(txt(375, 508, "lines  1..*", 15, MUTED, anchor="middle"))

    b.append(line(770, 500, 850, 500, sw=1.8, marker_start="diamond"))
    b.append(txt(810, 486, "delivery 1", 15, MUTED, anchor="middle"))

    b.append(line(925, 150, 925, 430, sw=1.8, marker_start="diamond"))
    b.append(txt(937, 300, "delivery  1", 15, MUTED))

    # dashed dependency result -> error
    b.append(path("M 1595 410 V 470", sw=1.8, dash="6 5", marker_end="arrow"))
    b.append(txt(1607, 444, "uses", 15, MUTED))

    # note panel
    nx, ny, nw, nh = 1050, 790, 690, 160
    b.append(rect(nx, ny, nw, nh, fill=SOFT_FILL, stroke=LINE, sw=1.5))
    b.append(txt(nx + 16, ny + 30, "说明", 18, BLUE, "bold"))
    b.append(txt(nx + 16, ny + 60, "1. 领域对象不含 ownerId，数据归属由仓储按当前 Account.id 过滤。", 16, INK))
    b.append(txt(nx + 16, ny + 88, "2. 金额单位均为分；Product.points = basePoints × 10。", 16, INK))
    b.append(txt(nx + 16, ny + 116, "3. OrderLine 保存成交时名称、单价与积分快照。", 16, INK))
    b.append(txt(nx + 16, ny + 144, "4. CheckoutError 为六种可判别结算失败原因。", 16, INK))
    save("fig2-domain-class", W, H, "".join(b))



def entity_box(x, y, w, title, rows, row_h=23):
    head_h = 44
    h = head_h + len(rows) * row_h + 12
    b = [rect(x, y, w, h, fill=PAPER, stroke=LINE, sw=2)]
    b.append(f'<rect x="{x}" y="{y}" width="{w}" height="{head_h}" fill="{HEAD_FILL}" stroke="{LINE}" stroke-width="2"/>')
    b.append(txt(x + w / 2, y + 29, title, 20, BLUE, "bold", "middle"))
    for i, r in enumerate(rows):
        y0 = y + head_h + 21 + i * row_h
        if isinstance(r, tuple):
            name, tag = r
            b.append(txt(x + 14, y0, name, 16, INK))
            if tag:
                b.append(txt(x + w - 14, y0, tag, 14, MUTED, "bold", "end"))
        else:
            b.append(txt(x + 14, y0, r, 16, INK))
    return "".join(b), h


def tag_label(x, y, s, anchor="middle"):
    # opaque background keeps labels readable over relationship lines
    w = max(20, len(s) * 9 + 8)
    x0 = x - w / 2 if anchor == "middle" else (x if anchor == "start" else x - w)
    return rect(x0, y - 15, w, 22, fill=PAPER, stroke=PAPER, sw=0) + txt(x, y, s, 15, MUTED, anchor=anchor)


def fig3():
    W, H = 1880, 1060
    b = []
    b.append(txt(40, 28, "图例：PK 主键  FK 外键  UQ 唯一  IX 索引；实线为 Room 声明外键，虚线为按 ID 过滤的逻辑关联", 16, MUTED))

    acct, _ = entity_box(40, 80, 320, "accounts（账号表）", [
        ("id: INTEGER", "PK"), ("username: TEXT", "UQ"), ("salt: BLOB", ""),
        ("verifier: BLOB", ""), ("admin: BOOLEAN", ""), ("sha256: BOOLEAN", ""),
        ("nickname: TEXT", ""), ("name: TEXT", ""), ("phone: TEXT", "")
    ])
    b.append(acct)
    addr, _ = entity_box(560, 50, 340, "addresses（收货地址表）", [
        ("id: INTEGER", "PK"), ("ownerId: INTEGER", "IX"), ("name: TEXT", ""),
        ("phone: TEXT", ""), ("address: TEXT", "")
    ])
    b.append(addr)
    cart, _ = entity_box(560, 280, 340, "cart_items（购物车项表）", [
        ("ownerId: INTEGER", "PK"), ("productId: INTEGER", "PK"), ("quantity: INTEGER", "")
    ])
    b.append(cart)
    orders, _ = entity_box(560, 530, 400, "orders（订单表）", [
        ("id: INTEGER", "PK"), ("requestId: TEXT", "UQ"), ("ownerId: INTEGER", "IX"),
        ("cashCents: INTEGER", ""), ("pointsSpent: INTEGER", ""), ("pointsEarned: INTEGER", ""),
        ("name: TEXT", ""), ("phone: TEXT", ""), ("address: TEXT", ""),
        ("shipped: BOOLEAN", ""), ("shippedAt: INTEGER", "NULL"), ("reminded: BOOLEAN", ""),
        ("reminderRead: BOOLEAN", ""), ("createdAt: INTEGER", "")
    ])
    b.append(orders)
    products, _ = entity_box(1010, 50, 340, "products（商品表）", [
        ("id: INTEGER", "PK"), ("name: TEXT", ""), ("note: TEXT", ""),
        ("cents: INTEGER", ""), ("category: TEXT", ""), ("basePoints: INTEGER", ""),
        ("stock: INTEGER", ""), ("listed: BOOLEAN", ""), ("imageUrl: TEXT", "")
    ])
    b.append(products)
    items, _ = entity_box(1100, 540, 360, "order_items（订单明细表）", [
        ("id: INTEGER", "PK"), ("orderId: INTEGER", "FK/IX"), ("productId: INTEGER", ""),
        ("name: TEXT", ""), ("quantity: INTEGER", ""), ("unitCents: INTEGER", ""),
        ("unitPoints: INTEGER", "")
    ])
    b.append(items)
    points, _ = entity_box(1500, 580, 330, "points_ledger（积分流水表）", [
        ("id: INTEGER", "PK"), ("orderId: INTEGER", "FK/IX"), ("delta: INTEGER", "")
    ])
    b.append(points)

    # 1 accounts -> addresses (logical)
    b.append(path("M 360 150 H 455 V 130 H 560", sw=1.8, dash="7 5"))
    b.append(tag_label(482, 118, "拥有 ownerId"))
    b.append(txt(374, 140, "1", 16, BLUE, "bold"))
    b.append(txt(544, 124, "N", 16, BLUE, "bold"))

    # 2 accounts -> cart_items (logical)
    b.append(path("M 360 250 H 455 V 342 H 560", sw=1.8, dash="7 5"))
    b.append(tag_label(482, 330, "拥有 ownerId"))
    b.append(txt(374, 240, "1", 16, BLUE, "bold"))
    b.append(txt(544, 336, "N", 16, BLUE, "bold"))

    # 3 accounts -> orders (logical)
    b.append(path("M 200 343 V 650 H 560", sw=1.8, dash="7 5"))
    b.append(tag_label(330, 638, "下单 ownerId"))
    b.append(txt(212, 360, "1", 16, BLUE, "bold"))
    b.append(txt(544, 644, "N", 16, BLUE, "bold"))

    # 4 products -> cart_items (logical)
    b.append(path("M 1010 250 H 930 V 330 H 900", sw=1.8, dash="7 5"))
    b.append(tag_label(970, 238, "对应 1:N"))
    b.append(txt(1012, 240, "1", 16, BLUE, "bold"))
    b.append(txt(906, 320, "N", 16, BLUE, "bold"))

    # 5 products -> order_items (logical)
    b.append(path("M 1200 313 V 540", sw=1.8, dash="7 5"))
    b.append(tag_label(1212, 430, "快照引用 1:N", anchor="start"))
    b.append(txt(1212, 330, "1", 16, BLUE, "bold"))
    b.append(txt(1212, 530, "N", 16, BLUE, "bold"))

    # 6 orders -> order_items (declared FK, cascade)
    b.append(line(960, 620, 1100, 620, sw=2))
    b.append(tag_label(1030, 608, "包含 1:N（FK）"))
    b.append(txt(972, 642, "1", 16, BLUE, "bold"))
    b.append(txt(1082, 642, "N", 16, BLUE, "bold"))

    # 7 orders -> points_ledger (declared FK)
    b.append(path("M 760 908 V 980 H 1655 V 705", sw=2))
    b.append(tag_label(1120, 968, "产生 1:N（FK）"))
    b.append(txt(772, 925, "1", 16, BLUE, "bold"))
    b.append(txt(1667, 724, "N", 16, BLUE, "bold"))

    b.append(txt(40, 1030, "说明：ownerId、cart_items.productId、order_items.productId 未声明外键；order_items.orderId 为 ON DELETE CASCADE，points_ledger.orderId 为 NO ACTION。", 15, MUTED))
    save("fig3-er", W, H, "".join(b))



def flow_box(x, y, w, h, lines, fill=PAPER, stroke=LINE, sw=1.8, size=16, bold_first=False):
    b = [rect(x, y, w, h, fill=fill, stroke=stroke, sw=sw)]
    n = len(lines)
    lh = 23
    start = y + h / 2 - (n - 1) * lh / 2 + 5
    for i, t in enumerate(lines):
        b.append(txt(x + w / 2, start + i * lh, t, size, INK, "bold" if (bold_first and i == 0) else "normal", "middle"))
    return "".join(b)


def diamond(cx, cy, w, h, text, size=16):
    pts = f"{cx},{cy - h/2} {cx + w/2},{cy} {cx},{cy + h/2} {cx - w/2},{cy}"
    b = [f'<polygon points="{pts}" fill="{PAPER}" stroke="{LINE}" stroke-width="1.8"/>']
    b.append(txt(cx, cy + 5, text, size, INK, "normal", "middle"))
    return "".join(b)


def fig4():
    W, H = 1880, 1460
    b = []
    # top
    b.append(f'<rect x="640" y="20" width="420" height="50" rx="25" fill="{HEAD_FILL}" stroke="{LINE}" stroke-width="1.8"/>')
    b.append(txt(850, 52, "打开应用，进入欢迎页", 17, INK, "bold", "middle"))
    b.append(line(850, 70, 850, 92, marker_end="arrow"))
    b.append(diamond(850, 134, 300, 84, "选择登录或注册"))
    # branch lines to columns
    b.append(path("M 700 134 H 320 V 210", marker_end="arrow"))
    b.append(txt(510, 124, "注册", 15, MUTED, "bold", "middle"))
    b.append(path("M 1000 134 H 1550 V 210", marker_end="arrow"))
    b.append(txt(1080, 124, "登录", 15, MUTED, "bold", "middle"))

    # ---------------- left: register
    lx, lw = 100, 440
    b.append(flow_box(lx, 210, lw, 68, ["输入账号、密码、确认密码", "点击“注册并登录”"]))
    b.append(line(320, 278, 320, 302, marker_end="arrow"))
    b.append(flow_box(lx, 302, lw, 52, ["ViewModel.authenticate(registering = true)"], size=15))
    b.append(line(320, 354, 320, 378, marker_end="arrow"))
    b.append(flow_box(lx, 378, lw, 68, ["LocalAccounts.register：规范化账号", "校验用户名格式与密码长度"]))
    b.append(line(320, 446, 320, 450, marker_end="arrow"))
    b.append(diamond(320, 496, 340, 92, "格式合法？"))
    b.append(line(490, 496, 580, 496, marker_end="arrow"))
    b.append(txt(534, 486, "否", 14, MUTED, "bold", "middle"))
    b.append(flow_box(580, 461, 230, 70, ["Invalid", "界面提示格式错误"], fill="#EFF1F4", stroke=MUTED, size=15))
    b.append(line(320, 542, 320, 586, marker_end="arrow"))
    b.append(txt(330, 568, "是", 14, MUTED, "bold"))
    b.append(diamond(320, 632, 400, 92, "账号为 admin 或已存在？"))
    b.append(line(520, 632, 580, 632, marker_end="arrow"))
    b.append(txt(548, 622, "是", 14, MUTED, "bold", "middle"))
    b.append(flow_box(580, 597, 230, 70, ["Taken", "提示已存在或不可注册"], fill="#EFF1F4", stroke=MUTED, size=15))
    b.append(line(320, 678, 320, 722, marker_end="arrow"))
    b.append(txt(330, 704, "否", 14, MUTED, "bold"))
    b.append(flow_box(lx, 722, lw, 92, ["生成 16 字节随机盐", "PBKDF2 派生 256 位校验值", "插入 accounts（admin = false）"]))
    b.append(line(320, 814, 320, 840, marker_end="arrow"))
    b.append(flow_box(lx, 840, lw, 52, ["返回 Success(account)"]))
    b.append(path("M 320 892 V 1260 H 340", marker_end="arrow"))

    # ---------------- right: login
    rx, rw = 1320, 460
    cx = 1550
    b.append(flow_box(rx, 210, rw, 68, ["输入账号、密码", "点击“登录账号”"]))
    b.append(line(cx, 278, cx, 302, marker_end="arrow"))
    b.append(flow_box(rx, 302, rw, 52, ["ViewModel.authenticate(registering = false)"], size=15))
    b.append(line(cx, 354, cx, 378, marker_end="arrow"))
    b.append(flow_box(rx, 378, rw, 68, ["LocalAccounts.login：规范化账号", "按同一规则校验格式"]))
    b.append(line(cx, 446, cx, 450, marker_end="arrow"))
    b.append(diamond(cx, 496, 360, 92, "格式合法？"))
    b.append(line(1370, 496, 1290, 496, marker_end="arrow"))
    b.append(txt(1330, 486, "否", 14, MUTED, "bold", "middle"))
    b.append(flow_box(1060, 461, 230, 70, ["Denied", "提示账号或密码错误"], fill="#EFF1F4", stroke=MUTED, size=15))
    b.append(line(cx, 542, cx, 586, marker_end="arrow"))
    b.append(txt(cx + 10, 568, "是", 14, MUTED, "bold"))
    b.append(flow_box(rx, 586, rw, 68, ["若 username = admin 且不存在", "首次创建默认管理员 admin/admin123"], size=15))
    b.append(line(cx, 654, cx, 684, marker_end="arrow"))
    b.append(flow_box(rx, 684, rw, 52, ["按 username 查询 accounts"]))
    b.append(line(cx, 736, cx, 762, marker_end="arrow"))
    b.append(diamond(cx, 805, 300, 86, "账号存在？"))
    b.append(line(1400, 805, 1290, 805, marker_end="arrow"))
    b.append(txt(1345, 795, "否", 14, MUTED, "bold", "middle"))
    b.append(flow_box(1060, 770, 230, 70, ["Denied", "提示账号或密码错误"], fill="#EFF1F4", stroke=MUTED, size=15))
    b.append(line(cx, 848, cx, 880, marker_end="arrow"))
    b.append(txt(cx + 10, 868, "是", 14, MUTED, "bold"))
    b.append(flow_box(rx, 880, rw, 76, ["读取 salt、sha256 与 verifier", "按记录参数派生候选校验值"], size=15))
    b.append(line(cx, 956, cx, 988, marker_end="arrow"))
    b.append(diamond(cx, 1033, 400, 90, "MessageDigest.isEqual 一致？", size=15))
    b.append(line(1350, 1033, 1290, 1033, marker_end="arrow"))
    b.append(txt(1320, 1023, "否", 14, MUTED, "bold", "middle"))
    b.append(flow_box(1060, 998, 230, 70, ["Denied", "提示账号或密码错误"], fill="#EFF1F4", stroke=MUTED, size=15))
    b.append(line(cx, 1078, cx, 1110, marker_end="arrow"))
    b.append(txt(cx + 10, 1098, "是", 14, MUTED, "bold"))
    b.append(flow_box(rx, 1110, rw, 52, ["返回 Success(account)"]))
    b.append(line(cx, 1162, cx, 1220, marker_end="arrow"))

    # merge
    mx, my, mw, mh = 340, 1220, 1240, 80
    b.append(rect(mx, my, mw, mh, fill=HEAD_FILL, stroke=LINE, sw=2))
    b.append(txt(mx + mw / 2, my + 31, "ViewModel：按 account 创建 RoomShoppingRepository，load() 订阅 shopping Flow", 17, INK, "bold", "middle"))
    b.append(txt(mx + mw / 2, my + 59, "保存当前登录账号，清空错误状态，进入主框架 PrototypeFrame", 16, INK, "normal", "middle"))
    b.append(line(960, 1300, 960, 1332))
    b.append(line(420, 1332, 1500, 1332))
    b.append(line(420, 1332, 420, 1360, marker_end="arrow"))
    b.append(line(1500, 1332, 1500, 1360, marker_end="arrow"))
    b.append(txt(690, 1322, "admin = false", 15, MUTED, "bold", "middle"))
    b.append(txt(1220, 1322, "admin = true", 15, MUTED, "bold", "middle"))
    b.append(flow_box(160, 1360, 520, 64, ["用户端：首页 / 分类 / 购物车 / 我的"], fill=SOFT_FILL, bold_first=True, size=17))
    b.append(flow_box(1240, 1360, 520, 64, ["管理员端：看板 / 商品 / 订单 / 我的"], fill=SOFT_FILL, bold_first=True, size=17))
    save("fig4-auth-flow", W, H, "".join(b))



def fig5():
    W, H = 1540, 1580
    b = []
    cx = 650
    mx = 380  # diamond left x, width 540

    b.append(f'<rect x="440" y="15" width="420" height="46" rx="23" fill="{HEAD_FILL}" stroke="{LINE}" stroke-width="1.8"/>')
    b.append(txt(650, 45, "确认订单页点击支付 / 确认兑换", 17, INK, "bold", "middle"))
    b.append(line(650, 61, 650, 78, marker_end="arrow"))

    b.append(flow_box(300, 78, 700, 60, ["组装 CheckoutRequest：requestId、addressId、cash、redeemed", "confirmedPrices、confirmedPoints"], size=15))
    b.append(line(cx, 138, cx, 154, marker_end="arrow"))
    b.append(flow_box(300, 154, 700, 60, ["ShoppingViewModel.submit：CAS 占用提交标志", "在 writes 互斥锁内调用仓储"], size=15))
    b.append(line(cx, 214, cx, 230, marker_end="arrow"))
    b.append(flow_box(300, 230, 700, 50, ["RoomShoppingRepository.submitCheckout → database.withTransaction"], size=15))
    b.append(line(cx, 280, cx, 296, marker_end="arrow"))

    # (y_center, text, error_title, error_desc, err_type)
    decisions = [
        (335, "当前用户已存在相同 requestId 的订单？", "Success(原 orderId)", "幂等返回，不重复扣减", "success"),
        (428, "ids = cash.keys + redeemed.keys 为空？", "Rejected(EMPTY)", "请选择要结算的商品", "reject"),
        (520, "存在数量不在 1..99 的条目？", "Rejected(CHANGED)", "数量非法或已变动", "reject"),
        (612, "地址不存在或不属于当前用户？", "Rejected(ADDRESS)", "收货地址已失效", "reject"),
        (705, "cash 非空且 cash != 当前购物车？", "Rejected(CHANGED)", "购物车已变动", "reject"),
        (798, "存在商品缺失或 listed = false？", "Rejected(UNAVAILABLE)", "商品不存在或已下架", "reject"),
        (890, "cash + redeemed 超过对应库存？", "Rejected(STOCK)", "库存不足", "reject"),
        (983, "现金行单价 != confirmedPrices[id]？", "Rejected(CHANGED)", "价格已变动", "reject"),
        (1077, "兑换行 points = 0 或 != confirmedPoints[id]？", "UNAVAILABLE / CHANGED", "不可兑换或积分已变", "reject"),
        (1171, "spent > 结算前积分余额？", "Rejected(POINTS)", "积分不足", "reject"),
    ]
    for i, (yc, q, etitle, edesc, etype) in enumerate(decisions):
        # connector from previous: for i=0 previous box bottom 280; later diamond bottom of prev
        if i == 0:
            top = 296
            b.append(diamond(cx, yc, 540, 78, q, size=15))
        else:
            top = yc - 39
            prev_bottom = decisions[i - 1][0] + 39
            b.append(line(cx, prev_bottom, cx, top, marker_end="arrow"))
            b.append(txt(cx + 10, prev_bottom + 16, "否", 14, MUTED, "bold"))
            b.append(diamond(cx, yc, 540, 78, q, size=15))
        # right branch (all conditions are phrased as the reject/idempotency hit test)
        fill = HEAD_FILL if etype == "success" else "#EFF1F4"
        stroke = LINE if etype == "success" else MUTED
        b.append(line(cx + 270, yc, 1120, yc, marker_end="arrow"))
        b.append(txt(990, yc - 8, "是", 14, MUTED, "bold", "middle"))
        b.append(flow_box(1120, yc - 30, 390, 60, [etitle, edesc], fill=fill, stroke=stroke, size=15))

    # after last diamond positive branch goes down to writes
    last_y = decisions[-1][0]
    b.append(line(cx, last_y + 39, cx, 1226, marker_end="arrow"))
    b.append(txt(cx + 10, last_y + 56, "否", 14, MUTED, "bold"))
    b.append(flow_box(230, 1226, 840, 68, [
        "逐商品 deductStock(cash + redeemed)：受影响行数必须为 1",
        "insertOrder → insertLines → insertPoints（-spent 与 earned，过滤 0）"
    ], size=15))
    b.append(line(cx, 1294, cx, 1310, marker_end="arrow"))
    b.append(flow_box(230, 1310, 840, 56, ["删除已结算现金商品对应的购物车行；事务提交"], size=15))
    b.append(line(cx, 1366, cx, 1382, marker_end="arrow"))
    b.append(flow_box(230, 1382, 840, 52, ["返回 Success(orderId)，清空 submitting；跳转“我的订单”"], fill=HEAD_FILL, size=15))
    b.append(rect(230, 1456, 1280, 86, fill=SOFT_FILL, stroke=LINE, sw=1.5))
    b.append(txt(248, 1484, "说明：任一校验失败均在写入前返回 Rejected(reason)，不改动库存、订单、积分与购物车。", 15, INK))
    b.append(txt(248, 1510, "SQL 写入异常触发事务回滚；ViewModel 捕获异常后通过 writeFailures 提示“未能保存本次修改，请重试。”", 15, INK))
    b.append(txt(248, 1534, "权限前提：仓储入口 check(!account.admin)，管理员账号不能调用 submitCheckout。", 15, INK))
    save("fig5-checkout-flow", W, H, "".join(b))



def state_box(x, y, w, h, title, lines):
    b = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="16" fill="{PAPER}" stroke="{LINE}" stroke-width="2.2"/>']
    b.append(txt(x + w / 2, y + 30, title, 19, BLUE, "bold", "middle"))
    for i, t in enumerate(lines):
        b.append(txt(x + w / 2, y + 60 + i * 24, t, 16, INK, "normal", "middle"))
    return "".join(b)


def fig6():
    W, H = 1720, 880
    b = []
    # initial pseudo-state
    b.append(f'<circle cx="55" cy="355" r="10" fill="{BLUE}"/>')
    b.append(line(65, 355, 140, 355, marker_end="arrow", sw=2))

    b.append(state_box(140, 290, 300, 130, "待发货 A（初始）", [
        "shipped = 0, reminded = 0", "reminderRead = 0"
    ]))
    b.append(state_box(610, 160, 340, 120, "待发货 B（已催未读）", [
        "shipped = 0, reminded = 1", "reminderRead = 0"
    ]))
    b.append(state_box(610, 470, 340, 120, "待发货 C（提醒已读）", [
        "shipped = 0, reminded = 1", "reminderRead = 1"
    ]))
    b.append(state_box(1190, 310, 400, 130, "已发货 D", [
        "shipped = 1, shippedAt = T", "reminderRead = reminded ? 1 : 0"
    ]))

    # A -> B
    b.append(path("M 290 290 V 75 H 780 V 160", marker_end="arrow", sw=2))
    b.append(txt(305, 32, "用户催发货 [shipped = 0 ∧ reminded = 0]", 15, INK, "bold"))
    b.append(txt(305, 56, "remindShipment → reminded ← 1，成功返回 true", 15, MUTED))
    # B -> C
    b.append(path("M 780 280 V 470", marker_end="arrow", sw=2))
    b.append(txt(800, 322, "管理员点击催发货提醒", 15, INK, "bold"))
    b.append(txt(800, 346, "[shipped = 0 ∧ reminded = 1]", 15, MUTED))
    b.append(txt(800, 370, "markReminderRead → reminderRead ← 1", 15, MUTED))
    # B -> D
    b.append(path("M 950 250 H 1040 V 345 H 1190", marker_end="arrow", sw=2))
    b.append(txt(995, 240, "标记发货", 15, INK, "bold", "middle"))
    # C -> D
    b.append(path("M 950 530 H 1080 V 380 H 1190", marker_end="arrow", sw=2))
    b.append(txt(995, 520, "标记发货", 15, INK, "bold", "middle"))
    # A -> D direct
    b.append(path("M 290 420 V 710 H 1390 V 440", marker_end="arrow", sw=2))
    b.append(txt(320, 694, "管理员直接发货 [shipped = 0]（reminded = 0 时 reminderRead 保持 0）", 15, INK, "bold"))
    b.append(txt(320, 738, "shipOrder：shipped ← 1，shippedAt ← now，reminderRead ← (reminded ? 1 : 0)；重复发货返回 false 且不改写 shippedAt", 15, MUTED))

    # legend / notes
    b.append(rect(140, 790, 1500, 66, fill=SOFT_FILL, stroke=LINE, sw=1.5))
    b.append(txt(158, 816, "状态说明：A 初始待发货；B 已催发货但管理员未读；C 管理员已点击提醒；D 已发货。", 15, INK))
    b.append(txt(158, 840, "催发货限定本人未发货且未催订单；发货限定未发货订单；remindShipment / shipOrder 均以 SQL 受影响行数 = 1 判定成功。", 15, MUTED))
    save("fig6-shipment-state", W, H, "".join(b))


if __name__ == "__main__":
    fig6()
    fig5()
    fig4()
    fig3()
    fig2()
    fig1()
