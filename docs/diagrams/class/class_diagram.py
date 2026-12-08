"""Генерация UML-диаграммы классов ServiceMailer (Graphviz DOT)."""
import html
import sys

DETAILED = "--overview" not in sys.argv
ONLY = None
TITLE = None
for a in sys.argv[1:]:
    if a.startswith("--packages="):
        ONLY = set(a.split("=", 1)[1].split(","))
    if a.startswith("--title="):
        TITLE = a.split("=", 1)[1]

# Пакет -> (заголовок, цвет заливки, цвет рамки)
PACKAGES = {
    "root":       ("ru.spbgut.lam",            "#F2F2F2", "#7F7F7F"),
    "gui":        ("ru.spbgut.lam.gui",        "#E6F4EA", "#3C8D50"),
    "io":         ("ru.spbgut.lam.io",         "#FDEBD8", "#C9781E"),
    "mail":       ("ru.spbgut.lam.mail",       "#E3EEFA", "#3A6EA8"),
    "crypto":     ("ru.spbgut.lam.crypto",     "#EEE6F7", "#7A53A6"),
    "model":      ("ru.spbgut.lam.model",      "#FFF6D6", "#B8962E"),
    "validation": ("ru.spbgut.lam.validation", "#FBE6EE", "#B0507A"),
    "ext":        ("Внешние библиотеки",       "#FFFFFF", "#9E9E9E"),
}

# (id, пакет, стереотип, поля, методы). Статические элементы помечены '$'.
CLASSES = [
    ("Main", "root", None, [
        "-$ RECIPIENTS_FILE: String", "-$ MESSAGE_FILE: String",
        "+$ CREDENTIALS_FILE: String", "-$ INIT_ARGUMENT: String",
        "-$ GUI_ARGUMENT: String", "-$ MIN_MASTER_PASSWORD_LENGTH: int",
    ], [
        "+$ main(String[]): void", "-$ runMailing(): void",
        "-$ printReadResult(ReadResult): void",
        "-$ createMailingService(Credentials): MailingService",
        "-$ printSendResults(List<SendResult>): void",
        "-$ formatSendResult(SendResult): String", "-$ runSetup(): void",
        "-$ ask(Scanner, String): String",
        "-$ validateSetupInput(String, String, String, String): String",
        "-$ saveCredentials(Credentials, String): void",
        "-$ loadCredentials(): Credentials",
    ]),
    ("GuiLauncher", "gui", "utility", [], [
        "- GuiLauncher()", "+$ main(String[]): void",
    ]),
    ("MailerApp", "gui", None, [
        "- recipientsField: TextField", "- messageField: TextField",
        "- masterPasswordField: PasswordField", "- statusLabel: Label",
        "- loadButton: Button", "- sendButton: Button",
        "- progressBar: ProgressBar", "- rows: ObservableList<RecipientRow>",
        "- stage: Stage",
    ], [
        "+ start(Stage): void", "- createForm(): GridPane",
        "- createTable(): TableView<RecipientRow>", "- onLoad(): void",
        "- createBrowseButton(TextField): Button", "- chooseFile(TextField): void",
        "- onSend(): void", "- loadCredentials(): Credentials",
        "- startMailing(MailingService): void",
        "- createMailingTask(MailingService, List<RecipientRow>): Task<List<SendResult>>",
        "- formatStatus(SendResult): String",
        "- onMailingFinished(List<SendResult>): void",
        "- onMailingFailed(Throwable): void",
        "- setControlsDisabled(boolean): void",
    ]),
    ("RecipientRow", "gui", None, [
        "- recipient: Recipient", "- status: StringProperty",
    ], [
        "+ RecipientRow(Recipient)", "+ getRecipient(): Recipient",
        "+ getEmail(): String", "+ getName(): String",
        "+ statusProperty(): StringProperty",
    ]),
    ("RecipientReader", "io", None, [
        "-$ HEADER: String", "-$ SEPARATOR: String",
    ], [
        "+ read(Path): ReadResult", "- parseLine(String): Recipient",
    ]),
    ("FileErrors", "io", "utility", [], [
        "- FileErrors()", "+$ describe(Exception): String",
    ]),
    ("MailingService", "mail", None, [
        "- mailSender: MailSender", "- messageTemplate: MessageTemplate",
        "- subject: String", "-$ DELAY_BETWEEN_MAIL_MS: long",
        "-$ SMTP_HOST: String", "-$ SMTP_PORT: int", "-$ AUTH_ERROR: String",
    ], [
        "+ MailingService(MailSender, MessageTemplate, String)",
        "+$ create(Credentials, Path): MailingService",
        "+ sendAll(List<Recipient>): List<SendResult>",
        "+ sendAll(List<Recipient>, Consumer<SendResult>): List<SendResult>",
        "- failRemaining(List<Recipient>, List<SendResult>, Consumer<SendResult>): void",
        "- sendOne(Recipient): SendResult",
        "- pause(): void",
    ]),
    ("MailSender", "mail", None, [
        "- config: MailConfig", "- session: Session",
    ], [
        "+ MailSender(MailConfig)", "+ send(String, String, String): void",
    ]),
    ("MessageTemplate", "mail", None, [
        "-$ NAME_PLACEHOLDER: String", "-$ GREETING: String", "- body: String",
    ], [
        "+ MessageTemplate(String)", "+ buildFor(Recipient): String",
        "+$ fromFile(Path): MessageTemplate",
    ]),
    ("MailConfig", "mail", "record", [
        "host: String", "port: int", "username: String", "password: String",
    ], ["+ toString(): String"]),
    ("CredentialStore", "crypto", None, [
        "-$ SEPARATOR: String", "- path: Path",
    ], [
        "+ CredentialStore(Path)", "+ exists(): boolean",
        "+ save(Credentials, String): void", "+ load(String): Credentials",
    ]),
    ("CryptoService", "crypto", "utility", [
        "-$ KEY_ALGORITHM: String", "-$ CIPHER_ALGORITHM: String",
        "-$ ITERATION: int", "-$ KEY_LENGTH_BITS: int", "-$ RANDOM: SecureRandom",
    ], [
        "+$ encrypt(String, String): String", "+$ decrypt(String, String): String",
        "-$ deriveKey(String, byte[]): SecretKey", "-$ randomBytes(int): byte[]",
    ]),
    ("Credentials", "model", "record", ["username: String", "password: String"],
     ["+ toString(): String"]),
    ("Recipient", "model", "record", ["email: String", "name: String"], []),
    ("ReadResult", "model", "record",
     ["recipients: List<Recipient>", "errors: List<String>"], []),
    ("SendResult", "model", "record",
     ["receiver: Recipient", "sent: boolean", "errorSent: String"], []),
    ("EmailValidator", "validation", "utility", ["-$ EMAIL_PATTERN: Pattern"], [
        "+$ isValid(String): boolean",
    ]),
    ("Application", "ext", "JavaFX", [], ["+ start(Stage): void"]),
]

# (от, к, тип, подпись). Типы: inherit, compose, assoc, dep
EDGES = [
    ("MailerApp", "Application", "inherit", ""),
    ("GuiLauncher", "MailerApp", "dep", "launch"),
    ("Main", "GuiLauncher", "dep", "режим --gui"),
    ("Main", "CredentialStore", "dep", ""),
    ("Main", "RecipientReader", "dep", ""),
    ("Main", "MailingService", "dep", "create"),
    ("Main", "FileErrors", "dep", ""),
    ("Main", "EmailValidator", "dep", ""),
    ("MailerApp", "RecipientRow", "compose", "rows  0..*"),
    ("MailerApp", "RecipientReader", "dep", ""),
    ("MailerApp", "CredentialStore", "dep", ""),
    ("MailerApp", "MailingService", "dep", "create"),
    ("MailerApp", "FileErrors", "dep", ""),
    ("RecipientRow", "Recipient", "assoc", "1"),
    ("RecipientReader", "EmailValidator", "dep", ""),
    ("RecipientReader", "ReadResult", "dep", "create"),
    ("MailingService", "MailSender", "compose", "1"),
    ("MailingService", "MessageTemplate", "compose", "1"),
    ("MailingService", "SendResult", "dep", "create"),
    ("MailSender", "MailConfig", "assoc", "1"),
    ("CredentialStore", "CryptoService", "dep", "AES-256-GCM"),
    ("CredentialStore", "Credentials", "dep", ""),
    ("ReadResult", "Recipient", "assoc", "0..*"),
    ("SendResult", "Recipient", "assoc", "1"),
]

FONT = "DejaVu Sans"


def member(text: str) -> str:
    """Строка члена класса: видимость, подчёркивание для static."""
    vis, static, rest = "", False, text
    if text[:1] in "+-#":
        vis, rest = text[0], text[1:]
        if rest.startswith("$"):
            static, rest = True, rest[1:]
        rest = rest.strip()
        vis = vis + " "
    body = html.escape(vis + rest)
    return f"<U>{body}</U>" if static else body


def label(cls) -> str:
    name, pkg, stereo, fields, methods = cls
    _, fill, border = PACKAGES[pkg]
    rows = []
    head = ""
    if stereo:
        head += f'<FONT POINT-SIZE="9" COLOR="#555555">«{html.escape(stereo)}»</FONT><BR/>'
    head += f'<B>{name}</B>'
    rows.append(f'<TR><TD BGCOLOR="{fill}" CELLPADDING="6">{head}</TD></TR>')
    if DETAILED:
        f_html = "<BR ALIGN=\"LEFT\"/>".join(member(f) for f in fields)
        m_html = "<BR ALIGN=\"LEFT\"/>".join(member(m) for m in methods)
        rows.append('<HR/>')
        rows.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT">{f_html}<BR ALIGN="LEFT"/></TD></TR>'
                    if fields else '<TR><TD HEIGHT="4"></TD></TR>')
        rows.append('<HR/>')
        rows.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT">{m_html}<BR ALIGN="LEFT"/></TD></TR>'
                    if methods else '<TR><TD HEIGHT="4"></TD></TR>')
    return (f'<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="0" CELLPADDING="4" '
            f'COLOR="{border}" BGCOLOR="white" STYLE="ROUNDED">{"".join(rows)}</TABLE>>')


def edge(src, dst, kind, text):
    style = {
        "inherit": 'arrowhead=onormal, style=solid, color="#333333"',
        "compose": 'arrowtail=diamond, dir=back, arrowhead=vee, style=solid, color="#3A6EA8", penwidth=1.6',
        "assoc":   'arrowhead=vee, style=solid, color="#555555"',
        "dep":     'arrowhead=vee, style=dashed, color="#8A8A8A"',
    }[kind]
    lab = f', xlabel=<<FONT POINT-SIZE="9" COLOR="#444444">{html.escape(text)}</FONT>>' if text else ""
    if kind == "compose":
        return f'  "{src}" -> "{dst}" [{style}{lab}];'
    return f'  "{src}" -> "{dst}" [{style}{lab}];'


def main():
    title = TITLE or ("Диаграмма классов приложения ServiceMailer" if DETAILED
                      else "Обзорная диаграмма классов ServiceMailer")
    classes = [c for c in CLASSES if ONLY is None or c[1] in ONLY]
    names = {c[0] for c in classes}
    out = [
        "digraph ServiceMailer {",
        f'  graph [fontname="{FONT}", fontsize=20, labelloc=t, label=<<B>{title}</B><BR/> >,'
        ' rankdir=TB, nodesep=0.45, ranksep=0.75, splines=spline, newrank=true,'
        ' pad=0.4, bgcolor="white", compound=true, forcelabels=true];',
        f'  node [shape=plain, fontname="{FONT}", fontsize=10];',
        f'  edge [fontname="{FONT}", fontsize=9, arrowsize=0.8];',
    ]
    for pkg, (ptitle, fill, border) in PACKAGES.items():
        members = [c for c in classes if c[1] == pkg]
        if not members:
            continue
        out.append(f'  subgraph "cluster_{pkg}" {{')
        out.append(f'    label=<<B>{html.escape(ptitle)}</B>>; labeljust=l; fontsize=12;'
                   f' style="rounded,dashed"; color="{border}"; fontcolor="{border}"; penwidth=1.4;')
        for c in members:
            out.append(f'    "{c[0]}" [label={label(c)}];')
        out.append("  }")
    for e in EDGES:
        if e[0] in names and e[1] in names:
            out.append(edge(*e))
    # Легенда
    legend = (
        '<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="2" CELLPADDING="3" COLOR="#9E9E9E">'
        '<TR><TD COLSPAN="2"><B>Обозначения</B></TD></TR>'
        '<TR><TD ALIGN="LEFT">——▷</TD><TD ALIGN="LEFT">наследование</TD></TR>'
        '<TR><TD ALIGN="LEFT"><FONT COLOR="#3A6EA8">◆——&gt;</FONT></TD><TD ALIGN="LEFT">композиция</TD></TR>'
        '<TR><TD ALIGN="LEFT">——&gt;</TD><TD ALIGN="LEFT">ассоциация</TD></TR>'
        '<TR><TD ALIGN="LEFT"><FONT COLOR="#8A8A8A">- - -&gt;</FONT></TD><TD ALIGN="LEFT">зависимость (использует)</TD></TR>'
        + ('<TR><TD ALIGN="LEFT">+ / −</TD><TD ALIGN="LEFT">public / private</TD></TR>'
           '<TR><TD ALIGN="LEFT"><U>член</U></TD><TD ALIGN="LEFT">static</TD></TR>' if DETAILED else '')
        + '</TABLE>>'
    )
    if True:
        out.append(f'  legend [shape=plain, label={legend}];')
        out.append('  { rank=sink; legend; }')
    out.append("}")
    print("\n".join(out))


if __name__ == "__main__":
    main()
