"""UML-диаграмма вариантов использования ServiceMailer (Graphviz DOT)."""
FONT = "DejaVu Sans"

USER_FILL, USER_BORDER = "#E3EEFA", "#3A6EA8"     # основные варианты
INC_FILL, INC_BORDER = "#F2F2F2", "#7F7F7F"       # включаемые
EXT_FILL, EXT_BORDER = "#FBE6EE", "#B0507A"       # расширяющие (ошибки)
ACCENT = "#C9781E"

# id: (текст, вид)
USE_CASES = {
    "uc_init":   ("Настроить учётные данные\n(--init)", "main"),
    "uc_cli":    ("Выполнить рассылку\nв консоли", "main"),
    "uc_load":   ("Загрузить список\nполучателей (GUI)", "main"),
    "uc_gui":    ("Выполнить рассылку\nиз графического интерфейса\n(--gui)", "main"),
    "uc_status": ("Отслеживать статус\nи прогресс отправки", "ext"),
    "inc_enc":   ("Зашифровать и сохранить\nучётные данные\n(AES-256-GCM)", "inc"),
    "inc_dec":   ("Ввести мастер-пароль\nи расшифровать\nучётные данные", "inc"),
    "inc_read":  ("Прочитать файл получателей\nи проверить адреса", "inc"),
    "inc_send":  ("Отправить письма\nс паузой 2 с", "inc"),
    "inc_tpl":   ("Сформировать письмо\n«Добрый день, {имя}!»", "inc"),
    "ext_auth":  ("Остановить рассылку\nпри ошибке авторизации", "err"),
    "ext_file":  ("Сообщить об ошибке\nчтения файла", "err"),
}

INCLUDES = [
    ("uc_init", "inc_enc"), ("uc_cli", "inc_dec"), ("uc_cli", "inc_read"),
    ("uc_cli", "inc_send"), ("uc_load", "inc_read"), ("uc_gui", "inc_dec"),
    ("uc_gui", "inc_send"), ("inc_send", "inc_tpl"),
]
# (расширяющий, базовый)
EXTENDS = [
    ("uc_status", "uc_gui"), ("ext_auth", "inc_send"), ("ext_file", "inc_read"),
]


def node(uid, text, kind):
    fill, border = {
        "main": (USER_FILL, USER_BORDER), "inc": (INC_FILL, INC_BORDER),
        "ext": (USER_FILL, USER_BORDER), "err": (EXT_FILL, EXT_BORDER),
    }[kind]
    bold = kind in ("main", "ext")
    fname = ', fontname="DejaVu Sans Bold"' if bold else ""
    lab = text.replace("\n", "\\n")
    return (f'    {uid} [shape=ellipse, style=filled, fillcolor="{fill}", color="{border}",'
            f' penwidth={1.8 if bold else 1.2}, fontsize={12 if bold else 11}, label="{lab}",'
            f' margin="0.18,0.08"{fname}];')


def actor(aid, img, text):
    return (f'  {aid} [shape=plain, label=<<TABLE BORDER="0" CELLSPACING="2">'
            f'<TR><TD><IMG SRC="{img}"/></TD></TR>'
            f'<TR><TD><B>{text}</B></TD></TR></TABLE>>];')


def main():
    out = [
        "digraph UseCases {",
        f'  graph [fontname="{FONT}", fontsize=20, labelloc=t,'
        ' label=<<B>Диаграмма вариантов использования ServiceMailer</B><BR/> >,'
        ' rankdir=LR, nodesep=0.35, ranksep=0.9, splines=spline, pad=0.4, bgcolor="white", newrank=true];',
        f'  node [fontname="{FONT}"];',
        f'  edge [fontname="{FONT}", fontsize=10, arrowsize=0.8];',
        actor("user", "actor.png", "Пользователь<BR/>(оператор рассылки)"),
        actor("smtp", "server.png", "SMTP-сервер<BR/>smtp.gmail.com:465"),
        actor("rcpt", "actor.png", "Получатель<BR/>письма"),
        '  subgraph cluster_system {',
        '    label=<<B>Система ServiceMailer</B>>; labeljust=l; fontsize=14;'
        f' style="rounded"; color="#555555"; penwidth=1.6; bgcolor="#FCFCFC"; margin=18;',
    ]
    for uid, (text, kind) in USE_CASES.items():
        out.append(node(uid, text, kind))
    out.append('    { rank=same; uc_init; uc_cli; uc_load; uc_gui; uc_status; }')
    out.append('    { rank=same; inc_enc; inc_dec; inc_read; inc_send; }')
    out.append('    { rank=same; inc_tpl; ext_auth; ext_file; }')
    out.append('    inc_read -> ext_file [style=invis];')
    out.append('    inc_send -> ext_auth [style=invis];')
    out.append('  }')
    # Ассоциации актёров
    for uc in ("uc_init", "uc_cli", "uc_load", "uc_gui", "uc_status"):
        out.append(f'  user -> {uc} [arrowhead=none, color="#333333", penwidth=1.3];')
    out.append(f'  inc_send -> smtp [arrowhead=none, color="{ACCENT}", penwidth=2.2,'
               f' xlabel=<<FONT COLOR="{ACCENT}">SMTP over SSL</FONT>>];')
    out.append('  smtp -> rcpt [style=dashed, color="#8A8A8A", arrowhead=vee,'
               ' label="доставка письма"];')
    for a, b in INCLUDES:
        out.append(f'  {a} -> {b} [style=dashed, color="#7F7F7F", arrowhead=vee,'
                   ' label="«include»", fontcolor="#555555"];')
    for a, b in EXTENDS:
        out.append(f'  {a} -> {b} [style=dashed, color="{EXT_BORDER}", arrowhead=vee,'
                   f' label="«extend»", fontcolor="{EXT_BORDER}", constraint=false];')
    legend = (
        '<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="2" CELLPADDING="3" COLOR="#9E9E9E">'
        '<TR><TD COLSPAN="2"><B>Обозначения</B></TD></TR>'
        f'<TR><TD BGCOLOR="{USER_FILL}" BORDER="1" COLOR="{USER_BORDER}">    </TD><TD ALIGN="LEFT">вариант использования, доступный пользователю</TD></TR>'
        f'<TR><TD BGCOLOR="{INC_FILL}" BORDER="1" COLOR="{INC_BORDER}">    </TD><TD ALIGN="LEFT">включаемый вариант («include»)</TD></TR>'
        f'<TR><TD BGCOLOR="{EXT_FILL}" BORDER="1" COLOR="{EXT_BORDER}">    </TD><TD ALIGN="LEFT">обработка ошибки («extend»)</TD></TR>'
        f'<TR><TD><FONT COLOR="{ACCENT}">━━</FONT></TD><TD ALIGN="LEFT">взаимодействие с почтовым сервером</TD></TR>'
        '</TABLE>>'
    )
    out.append(f'  legend [shape=plain, label={legend}];')
    out.append('  { rank=same; smtp; }')
    out.append('  { rank=same; rcpt; legend; }')
    out.append('  { rank=min; user; }')
    out.append('  smtp -> legend [style=invis];')
    out.append("}")
    print("\n".join(out))


if __name__ == "__main__":
    main()
