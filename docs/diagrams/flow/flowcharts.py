"""Схемы алгоритмов ServiceMailer по ГОСТ 19.701-90 (Graphviz DOT)."""
import html
import pathlib

FONT = "DejaVu Sans"

STYLE = {
    # тип: (форма, заливка, рамка)
    "term": ("box", "#EDEDED", "#333333"),        # терминатор
    "proc": ("box", "#FFFFFF", "#333333"),        # процесс
    "dec":  ("diamond", "#FFF6D6", "#8A6D1E"),    # решение
    "io":   ("parallelogram", "#E3EEFA", "#3A6EA8"),  # данные (ввод/вывод)
    "pre":  ("pre", "#E6F4EA", "#3C8D50"),        # предопределённый процесс
    "err":  ("parallelogram", "#FBE6EE", "#B0507A"),  # вывод сообщения об ошибке
    "net":  ("box", "#FDEBD8", "#C9781E"),        # обмен с SMTP-сервером
}


def esc(text):
    return html.escape(text).replace("\n", "<BR/>")


def node(nid, kind, text):
    shape, fill, border = STYLE[kind]
    if shape == "pre":
        lab = (f'<<TABLE BORDER="1" CELLBORDER="1" CELLSPACING="0" CELLPADDING="7" COLOR="{border}" '
               f'BGCOLOR="{fill}"><TR><TD WIDTH="8"></TD><TD>{esc(text)}</TD><TD WIDTH="8"></TD></TR></TABLE>>')
        return f'  {nid} [shape=plain, label={lab}];'
    extra = ""
    if kind == "term":
        extra = ', style="rounded,filled", penwidth=1.6'
    elif shape == "parallelogram":
        extra = ', style=filled, margin="0.02,0.04"'
    elif kind == "net":
        extra = ', style="filled,bold"'
    else:
        extra = ', style=filled'
    if shape == "diamond":
        extra += ', margin="0.05,0.05"'
    return (f'  {nid} [shape={shape}, fillcolor="{fill}", color="{border}"{extra},'
            f' label=<{esc(text)}>];')


def edge(a, b, label="", kind=""):
    attrs = []
    if label:
        color = {"да": "#2E7D32", "нет": "#B0507A"}.get(label, "#444444")
        attrs.append(f'xlabel=<<FONT COLOR="{color}"><B>{esc(label)}</B></FONT>>')
    if kind == "back":
        attrs.append('constraint=false')
    if kind == "err":
        attrs.append('color="#B0507A"')
    return f'  {a} -> {b} [{", ".join(attrs)}];'


def build(title, nodes, edges, ranks=(), main=()):
    out = [
        "digraph Flow {",
        f'  graph [fontname="{FONT}", fontsize=18, labelloc=t, label=<<B>{esc(title)}</B><BR/> >,'
        ' rankdir=TB, nodesep=0.5, ranksep=0.4, splines=ortho, pad=0.4, bgcolor="white",'
        ' forcelabels=true];',
        f'  node [fontname="{FONT}", fontsize=11, width=2.6, height=0.55, margin="0.15,0.06"];',
        f'  edge [fontname="{FONT}", fontsize=10, arrowsize=0.7, color="#333333", penwidth=1.2];',
    ]
    for n in nodes:
        line = node(*n)
        if n[0] in main:
            line = line[:-2] + ', group=main];'
        out.append(line)
    if any(n[0] == "end" for n in nodes):
        out.append("  { rank=max; end; }")
    out += [edge(*e) for e in edges]
    for r in ranks:
        out.append("  { rank=same; " + "; ".join(r) + "; }")
    out.append("}")
    return "\n".join(out)


CHARTS = {}

# 1. Общий алгоритм работы приложения
CHARTS["6_flow_main"] = build(
    "Схема алгоритма работы приложения (метод Main.main)",
    [
        ("start", "term", "Начало"),
        ("args", "io", "Аргументы командной строки args"),
        ("log", "proc", "Запись в журнал\n«Программа запущена»"),
        ("mode", "proc", "mode = args[0] или пустая строка"),
        ("is_init", "dec", "mode =\n«--init»?"),
        ("is_gui", "dec", "mode =\n«--gui»?"),
        ("setup", "pre", "Настройка учётных данных\nrunSetup()"),
        ("gui", "pre", "Запуск графического интерфейса\nGuiLauncher.main()"),
        ("mail", "pre", "Рассылка в консоли\nrunMailing()"),
        ("rt", "dec", "Возникло\nнепредвиденное\nисключение?"),
        ("rt_msg", "err", "Вывод и запись в журнал\n«Непредвиденная ошибка»"),
        ("end", "term", "Конец"),
    ],
    [
        ("start", "args"), ("args", "log"), ("log", "mode"), ("mode", "is_init"),
        ("is_init", "setup", "да"), ("is_init", "is_gui", "нет"),
        ("is_gui", "gui", "да"), ("is_gui", "mail", "нет"),
        ("setup", "rt"), ("gui", "rt"), ("mail", "rt"),
        ("rt", "rt_msg", "да"), ("rt", "end", "нет"), ("rt_msg", "end"),
    ],
    ranks=[("setup", "gui", "mail")],
    main=["start", "args", "log", "mode", "is_init", "is_gui", "mail", "rt", "end"],
)

# 2. Алгоритм рассылки (консоль)
CHARTS["7_flow_mailing"] = build(
    "Схема алгоритма рассылки писем (runMailing и MailingService.sendAll)",
    [
        ("start", "term", "Начало"),
        ("exists", "dec", "Файл\nconfig/credentials.enc\nсуществует?"),
        ("no_file", "err", "Вывод: «Сначала выполните\nнастройку с параметром --init»"),
        ("ask", "io", "Ввод мастер-пароля"),
        ("decrypt", "proc", "Расшифровать учётные данные\n(PBKDF2 + AES-256-GCM)"),
        ("dec_ok", "dec", "Расшифровка\nуспешна?"),
        ("bad_pw", "err", "Вывод: «Неверный мастер-пароль\nили файл повреждён»"),
        ("read", "pre", "Чтение и проверка получателей\nRecipientReader.read()"),
        ("read_ok", "dec", "Файл\nпрочитан?"),
        ("file_err", "err", "Вывод: «Ошибка чтения файла»\n(FileErrors.describe)"),
        ("print_read", "io", "Вывод числа корректных\nполучателей и ошибок"),
        ("any", "dec", "Есть корректные\nполучатели?"),
        ("cancel", "err", "Вывод: «Нет корректных\nполучателей — рассылка отменена»"),
        ("tpl", "proc", "Загрузить шаблон письма\ndata/message.txt"),
        ("i0", "proc", "i = 0"),
        ("loop", "dec", "i < числа\nполучателей?"),
        ("build", "proc", "Сформировать письмо:\n«Добрый день, {имя}!» + текст"),
        ("send", "net", "Отправить письмо через\nSMTP-сервер (SSL, порт 465)"),
        ("auth", "dec", "Ошибка\nавторизации?"),
        ("fail_rest", "proc", "Отметить всех оставшихся\nполучателей как неотправленных"),
        ("ok", "dec", "Письмо\nотправлено?"),
        ("res_ok", "proc", "Результат: «отправлено»"),
        ("res_err", "proc", "Результат: «ошибка» + текст"),
        ("last", "dec", "Последний\nполучатель?"),
        ("pause", "proc", "Пауза 2 с (ограничение\nмассовой рассылки)"),
        ("inc", "proc", "i = i + 1"),
        ("report", "io", "Вывод результатов:\n«Отправлено N из M»"),
        ("end", "term", "Конец"),
    ],
    [
        ("start", "exists"),
        ("exists", "ask", "да"), ("exists", "no_file", "нет"),
        ("ask", "decrypt"), ("decrypt", "dec_ok"),
        ("dec_ok", "read", "да"), ("dec_ok", "bad_pw", "нет"),
        ("read", "read_ok"),
        ("read_ok", "print_read", "да"), ("read_ok", "file_err", "нет"),
        ("print_read", "any"),
        ("any", "tpl", "да"), ("any", "cancel", "нет"),
        ("tpl", "i0"), ("i0", "loop"),
        ("loop", "build", "да"), ("loop", "report", "нет"),
        ("build", "send"), ("send", "auth"),
        ("auth", "fail_rest", "да"), ("auth", "ok", "нет"),
        ("fail_rest", "report"),
        ("ok", "res_ok", "да"), ("ok", "res_err", "нет"),
        ("res_ok", "last"), ("res_err", "last"),
        ("last", "pause", "нет"), ("last", "inc", "да"),
        ("pause", "inc"), ("inc", "loop", "", "back"),
        ("report", "end"),
        ("no_file", "end"), ("bad_pw", "end"), ("file_err", "end"), ("cancel", "end"),
    ],
    ranks=[("res_ok", "res_err")],
    main=["start", "exists", "ask", "decrypt", "dec_ok", "read", "read_ok", "print_read", "any",
          "tpl", "i0", "loop", "build", "send", "auth", "ok", "res_ok", "last", "inc"],
)

# 3. Алгоритм настройки учётных данных
CHARTS["8_flow_setup"] = build(
    "Схема алгоритма настройки учётных данных (runSetup, параметр --init)",
    [
        ("start", "term", "Начало"),
        ("input", "io", "Ввод: email отправителя, пароль приложения,\nмастер-пароль, повтор мастер-пароля"),
        ("v_email", "dec", "Email\nкорректен?"),
        ("v_pass", "dec", "Пароль\nприложения\nне пустой?"),
        ("v_len", "dec", "Длина\nмастер-пароля\n≥ 8?"),
        ("v_eq", "dec", "Мастер-пароли\nсовпадают?"),
        ("err", "err", "Вывод: «Ошибка: …» и запись\nв журнал «Настройка отклонена»"),
        ("salt", "proc", "Сгенерировать соль (16 байт)\nи вектор IV (12 байт)"),
        ("key", "proc", "Получить ключ из мастер-пароля:\nPBKDF2WithHmacSHA256, 600 000 итераций"),
        ("enc", "proc", "Зашифровать строку «email + разделитель + пароль»\nалгоритмом AES-256-GCM"),
        ("save", "io", "Записать Base64(соль | IV | шифртекст)\nв файл config/credentials.enc"),
        ("done", "io", "Вывод: «Данные сохранены»"),
        ("end", "term", "Конец"),
    ],
    [
        ("start", "input"), ("input", "v_email"),
        ("v_email", "v_pass", "да"), ("v_email", "err", "нет"),
        ("v_pass", "v_len", "да"), ("v_pass", "err", "нет"),
        ("v_len", "v_eq", "да"), ("v_len", "err", "нет"),
        ("v_eq", "salt", "да"), ("v_eq", "err", "нет"),
        ("salt", "key"), ("key", "enc"), ("enc", "save"), ("save", "done"),
        ("done", "end"), ("err", "end"),
    ],
    main=["start", "input", "v_email", "v_pass", "v_len", "v_eq", "salt", "key", "enc", "save", "done", "end"],
)

# 4. Алгоритм чтения файла получателей
CHARTS["9_flow_reader"] = build(
    "Схема алгоритма чтения файла получателей (RecipientReader.read)",
    [
        ("start", "term", "Начало"),
        ("readall", "io", "Прочитать все строки файла\n(кодировка UTF-8)"),
        ("init", "proc", "Пустые списки получателей и ошибок,\nмножество использованных адресов"),
        ("loop", "dec", "Есть ещё\nстроки?"),
        ("strip", "proc", "line = очередная строка\nбез пробелов по краям"),
        ("empty", "dec", "Строка пустая\nили заголовок\n«email;name»?"),
        ("parts", "dec", "Ровно два поля\nчерез «;»?"),
        ("valid", "dec", "Email\nкорректен\n(EmailValidator)?"),
        ("name", "dec", "Имя\nуказано?"),
        ("dup", "dec", "Адрес уже\nвстречался?"),
        ("add", "proc", "Добавить получателя в список"),
        ("err", "proc", "Добавить в список ошибок:\n«Строка N: причина ошибки»"),
        ("result", "io", "Вернуть ReadResult\n(получатели, ошибки)"),
        ("end", "term", "Конец"),
    ],
    [
        ("start", "readall"), ("readall", "init"), ("init", "loop"),
        ("loop", "strip", "да"), ("loop", "result", "нет"),
        ("strip", "empty"),
        ("empty", "loop", "да", "back"), ("empty", "parts", "нет"),
        ("parts", "valid", "да"), ("parts", "err", "нет"),
        ("valid", "name", "да"), ("valid", "err", "нет"),
        ("name", "dup", "да"), ("name", "err", "нет"),
        ("dup", "add", "нет"), ("dup", "err", "да"),
        ("add", "loop", "", "back"), ("err", "loop", "", "back"),
        ("result", "end"),
    ],
    main=["start", "readall", "init", "loop", "strip", "empty", "parts", "valid", "name", "dup", "add"],
)

# 5. Алгоритм отправки из графического интерфейса
CHARTS["10_flow_gui"] = build(
    "Схема алгоритма рассылки из графического интерфейса (MailerApp)",
    [
        ("start", "term", "Нажатие кнопки «Отправить»"),
        ("rows", "dec", "Список\nполучателей\nзагружен?"),
        ("m_rows", "err", "«Сначала загрузите получателей»"),
        ("pw", "dec", "Мастер-пароль\nвведён?"),
        ("m_pw", "err", "«Введите мастер-пароль»"),
        ("dec", "proc", "Расшифровать учётные данные,\nочистить поле мастер-пароля"),
        ("dec_ok", "dec", "Расшифровка\nуспешна?"),
        ("m_dec", "err", "«Неверный мастер-пароль»"),
        ("tpl", "dec", "Файл письма\nпрочитан?"),
        ("m_tpl", "err", "«Ошибка чтения файла письма»"),
        ("lock", "proc", "Заблокировать кнопки,\nпривязать индикатор прогресса"),
        ("task", "pre", "Фоновая задача Task:\nMailingService.sendAll(получатели, listener)"),
        ("each", "proc", "После каждого письма:\nupdateProgress(i, n);\nPlatform.runLater → статус строки"),
        ("done", "dec", "Задача\nзавершилась\nуспешно?"),
        ("ok", "io", "«Отправлено N из M»"),
        ("fail", "err", "«Непредвиденная ошибка»"),
        ("unlock", "proc", "Разблокировать кнопки"),
        ("end", "term", "Конец"),
    ],
    [
        ("start", "rows"),
        ("rows", "pw", "да"), ("rows", "m_rows", "нет"),
        ("pw", "dec", "да"), ("pw", "m_pw", "нет"),
        ("dec", "dec_ok"),
        ("dec_ok", "tpl", "да"), ("dec_ok", "m_dec", "нет"),
        ("tpl", "lock", "да"), ("tpl", "m_tpl", "нет"),
        ("lock", "task"), ("task", "each"), ("each", "done"),
        ("done", "ok", "да"), ("done", "fail", "нет"),
        ("ok", "unlock"), ("fail", "unlock"), ("unlock", "end"),
        ("m_rows", "end"), ("m_pw", "end"), ("m_dec", "end"), ("m_tpl", "end"),
    ],
    ranks=[("ok", "fail")],
    main=["start", "rows", "pw", "dec", "dec_ok", "tpl", "lock", "task", "each", "done", "ok", "unlock", "end"],
)

LEGEND_NODES = [
    ("l_term", "term", "Начало / Конец"), ("l_proc", "proc", "Процесс"),
    ("l_dec", "dec", "Решение"), ("l_io", "io", "Данные\n(ввод / вывод)"),
    ("l_pre", "pre", "Предопределённый\nпроцесс"), ("l_err", "err", "Вывод сообщения\nоб ошибке"),
    ("l_net", "net", "Обмен с\nSMTP-сервером"),
]
CHARTS["11_flow_legend"] = build("Условные обозначения схем алгоритмов (ГОСТ 19.701-90)",
                                 LEGEND_NODES, [], ranks=[tuple(n[0] for n in LEGEND_NODES)])

if __name__ == "__main__":
    out = pathlib.Path("out")
    out.mkdir(exist_ok=True)
    for name, dot in CHARTS.items():
        (out / f"{name}.dot").write_text(dot, encoding="utf-8")
    print("\n".join(CHARTS))
