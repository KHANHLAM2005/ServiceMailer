"""Rebuild only diagrams_2. Never writes application source or the original diagrams."""
from pathlib import Path
import ast, json, hashlib, subprocess, re
from drawing import Canvas, ladder, wrap, esc, INK, ACCENT, MUTED, TINT

OUT=Path(__file__).resolve().parents[1]
PROJECT=OUT.parents[1]
OLD=OUT.parent/'diagrams'
MANIFEST=[]
def emit(c):
    m=c.save(OUT);MANIFEST.append(m);print(m['id'],m['width'],m['height'],m['print_height_mm'])
def src(name):
    return 'src/main/java/ru/spbgut/lam/'+name+'.java'
def flow(name,title,steps,notes,sources,old=()):
    c=ladder(name,title,steps,notes,[src(s)for s in sources],old)
    if name=='06_flow_main':
        c.edge('setup','end',sides=('right','right'))
        c.edge('open','end',sides=('right','right'))
    if name=='07b_flow_send_all':c.edge('inc','next',sides=('left','left'))
    if name=='09a_flow_reader':
        c.edge('add','next',sides=('left','left'))
    if name=='10b_flow_gui_credentials':c.edge('bad','clear',sides=('bottom','right'))
    emit(c)

# Read the existing authored model as data, not as executable code.
tree=ast.parse((OLD/'class/class_diagram.py').read_text())
classes=next(ast.literal_eval(n.value)for n in tree.body if isinstance(n,ast.Assign)and any(isinstance(t,ast.Name)and t.id=='CLASSES'for t in n.targets))
C={name:{'package':pkg,'stereo':st,'fields':list(f),'methods':list(m)}for name,pkg,st,f,m in classes}
for name in ['Main','RecipientReader','MailingService']:C[name]['fields'].append('-$ LOGGER: Logger')
C['MailingService']['fields'].append('-$ SUBJECT: String')
C['MailerApp']['fields'][:0]=['-$ TITLE: String','-$ WIDTH: double','-$ HEIGHT: double']
C['CryptoService']['fields'][2:2]=['-$ SALT_LENGTH: int','-$ IV_LENGTH: int','-$ TAG_LENGTH_BITS: int']
C['CryptoService']['methods'].insert(0,'- CryptoService()')
C['EmailValidator']['methods'].insert(0,'- EmailValidator()')
for name in ['Credentials','Recipient','ReadResult','SendResult','MailConfig']:
    C[name]['fields']=['- '+v+' {readOnly}'for v in C[name]['fields']]

def class_sheet(slug,title,names,old,width=1000,notes=()):
    sources=[src((''if C[n]['package']=='root'else C[n]['package']+'/')+n)for n in names]
    c=Canvas(slug,title,'Поля и явно объявленные операции',width,notes=[*notes,'Подчёркнуто: static. Знаки + / −: public / private. Неявные члены Java не перечислены.'],sources=sources,old=[old],group='D1')
    positions=[]
    if len(names)<=3 and width==1000:
        for i,n in enumerate(names):
            positions.append((32 if i%2==0 else 520,112 if i<2 else 392,448))
    else:
        ys=[112,112]
        for i,n in enumerate(names):
            col=i%2;positions.append((32 if col==0 else 392,ys[col],296))
            d=C[n]
            h=60+sum(sum(len(wrap(v.replace('$',''),264,14,'mono'))for v in sec)*18+20 for sec in [d['fields'],d['methods']]if sec)
            ys[col]+=h+28
    for n,(x,y,w)in zip(names,positions):
        d=C[n];c.classbox(n,n,'ru.spbgut.lam'+(''if d['package']=='root'else'.'+d['package']),d['fields'],d['methods'],x,y,w,d['stereo']or'')
    return c

# D1: a small system view plus printable full-member plates and relationship views.
c=Canvas('00_package_overview','Компоненты ServiceMailer','Обзор семи пакетов приложения',1000,
 notes=['Main выбирает режим. CLI и GUI используют общие классы чтения файлов, защиты данных и рассылки.','Это обзор пакетов; отношения между отдельными классами приведены на листах 02–04.'],
 sources=[src('Main'),src('gui/MailerApp'),src('mail/MailingService')],old=['class/0_class_overview'],group='D1')
for key,lab,x,y,w in [
 ('root','ru.spbgut.lam\nMain',360,112,280),
 ('gui','gui\nGuiLauncher · MailerApp\nRecipientRow',32,264,280),
 ('mail','mail\nMailingService · MailSender\nMessageTemplate · MailConfig',360,264,280),
 ('crypto','crypto\nCredentialStore\nCryptoService',688,264,280),
 ('io','io\nRecipientReader · FileErrors',32,464,280),
 ('model','model\nRecipient · ReadResult\nSendResult · Credentials',360,464,280),
 ('validation','validation\nEmailValidator',688,464,280)]:c.node(key,lab,x,y,w,accent=key=='mail',size=16)
for a,b in [('root','gui'),('root','mail'),('root','crypto'),('gui','io'),('mail','model'),('io','validation')]:c.edge(a,b,'dep')
emit(c)
emit(class_sheet('01a_class_entry','Классы точки входа',['Main','GuiLauncher'],'class/1_class_full',notes=['Главная точка входа и оболочка запуска JavaFX. Связи см. лист 02.']))
gui_all=C['MailerApp']['methods'];C['MailerApp']['methods']=[]
emit(class_sheet('01b1_class_gui_fields','MailerApp: поля интерфейса',['MailerApp'],'class/2_class_gui',notes=['Операции приведены на листе 01b2. Анонимный Task показан отдельно в алгоритме и последовательности.']))
C['MailerApp']['methods']=gui_all;gui_fields=C['MailerApp']['fields'];C['MailerApp']['fields']=[]
emit(class_sheet('01b2_class_gui_operations','MailerApp: операции интерфейса',['MailerApp'],'class/2_class_gui',notes=['Поля приведены на листе 01b1. Вложенные processed и call() относятся к анонимному Task.']))
C['MailerApp']['fields']=gui_fields
emit(class_sheet('01c_class_mail','Классы рассылки и шаблона',['MailingService','MessageTemplate'],'class/3_class_mail_model',notes=['Объекты sender и template передаются в constructor; композиция не предполагается.']))
emit(class_sheet('01d_class_crypto','Классы защиты учётных данных',['CredentialStore','CryptoService'],'class/4_class_crypto_io',notes=['Приведены все явно объявленные поля и операции этих классов, включая параметры GCM.']))
emit(class_sheet('01e_class_io_validation','Чтение файлов и проверка адресов',['RecipientReader','EmailValidator','FileErrors'],'class/4_class_crypto_io',notes=['FileErrors используется точками вывода CLI/GUI. Он не вызывается из RecipientReader.']))
emit(class_sheet('01f_class_models','Модель данных и строка таблицы',['Credentials','Recipient','ReadResult','SendResult','RecipientRow'],'class/3_class_mail_model',720,notes=['Credentials/Recipient/ReadResult/SendResult: model. RecipientRow: gui.','readOnly запрещает переназначение ссылки; содержимое List не становится неизменяемым.']))
emit(class_sheet('01g_class_sender_config','Отправитель SMTP и конфигурация',['MailSender','MailConfig'],'class/3_class_mail_model',notes=['Оба класса находятся в mail. Пароль показан как имя поля, реальные значения не используются.']))

def relations(slug,title,names,edges,old,notes=()):
    c=Canvas(slug,title,'Представление связей; состав членов см. листы 01a–01g',1000,
       notes=[*notes,'Стрелки: навигация (сплошная), зависимость (пунктир), наследование (полый треугольник).','Числа — кратности. Разрыв линии на пересечении означает отсутствие соединения.'],old=[old],group='D1')
    for name,x,y in names:
        stereotype='abstract JavaFX'if name=='Application'else C[name]['stereo']or''
        compact={'MailingService':'+ sendAll(...): List<SendResult>','MailSender':'+ send(...): void','MessageTemplate':'+ buildFor(Recipient): String','CredentialStore':'+ load(String): Credentials','CryptoService':'+$ decrypt(...): String','RecipientRow':'+ statusProperty(): StringProperty'}
        fields=[];methods=[compact[name]]if name in compact else C[name]['methods'][:1]
        if name=='Application':methods=['+ start(Stage): void {abstract}']
        c.classbox(name,name,'',fields,methods,x,y,264,stereotype,abstract=name=='Application')
    for a,b,kind,*extra in edges:c.edge(a,b,kind,multiplicity=extra[0]if extra else None)
    c.sources=[src((''if C[n]['package']=='root'else C[n]['package']+'/')+n)for n,_,_ in names if n!='Application']
    emit(c)
relations('02_class_gui_relations','Связи точки входа и GUI',
 [('Main',32,112),('GuiLauncher',368,112),('MailerApp',704,112),('CredentialStore',32,280),('MailingService',368,280),('RecipientRow',704,280),('Application',704,432)],
 [('Main','GuiLauncher','dep'),('GuiLauncher','MailerApp','dep'),('Main','CredentialStore','dep'),('Main','MailingService','dep'),('MailerApp','CredentialStore','dep'),('MailerApp','MailingService','dep'),('MailerApp','RecipientRow','assoc',('1','0..*')),('MailerApp','Application','inherit')],
 'class/2_class_gui',notes=['Это выбранные связи GUI; связи с io и типами результатов см. исходный код и обзор пакетов.'])
relations('03_class_mail_relations','Связи рассылки и модели',
 [('RecipientRow',32,112),('MailingService',368,112),('MailSender',32,280),('MessageTemplate',704,280),('MailConfig',32,432),('SendResult',368,432),('Recipient',704,432)],
 [('RecipientRow','Recipient','assoc',('0..*','1')),('MailingService','MailSender','assoc',('0..*','1')),('MailingService','MessageTemplate','assoc',('0..*','1')),('MailSender','MailConfig','assoc',('0..*','1')),('MailingService','SendResult','dep'),('MessageTemplate','Recipient','dep'),('SendResult','Recipient','assoc',('0..*','1')),('MailingService','Recipient','dep')],
 'class/3_class_mail_model',notes=['Один sender/template можно передать нескольким сервисам. Factory также создаёт MailConfig.'])
relations('04_class_crypto_io_relations','Связи защиты и чтения файлов',
 [('CredentialStore',32,112),('RecipientReader',368,112),('EmailValidator',704,112),('CryptoService',32,280),('ReadResult',368,280),('Credentials',32,432),('Recipient',704,432)],
 [('CredentialStore','CryptoService','dep'),('CredentialStore','Credentials','dep'),('RecipientReader','EmailValidator','dep'),('RecipientReader','ReadResult','dep'),('RecipientReader','Recipient','dep'),('ReadResult','Recipient','assoc',('0..*','0..*'))],
 'class/4_class_crypto_io',notes=['FileErrors и его вызовы показаны на листе 01e и в алгоритмах CLI/GUI.'])

# D2: user goals kept separate from implementation/data flow outside the system.
c=Canvas('05a_usecase_goals','Варианты использования ServiceMailer','Цели оператора и внешний участник SMTP',1000,notes=['Ассоциации связывают актёра с его действиями. Доставка в почтовый ящик выполняется вне ServiceMailer.','Текущий GUI показывает прогресс автоматически; отдельное необязательное расширение для этого не введено.'],old=['usecase/5_usecase'],group='D2')
c.edge_svg.append('<rect x="240" y="96" width="536" height="448" rx="4" fill="none" stroke="#8a939c"/>')
c.edge_svg.append(c.text(256,120,'ServiceMailer',14,face='bold',fill=ACCENT))
c.node('operator','«actor»\nОператор',32,280,176,'process',h=96)
for key,label,x,y in [('setup','Настроить учётные данные\n(--init)',360,144),('load','Загрузить получателей\nв GUI',360,280),('mail','Выполнить рассылку\n(CLI / GUI)',360,416)]:c.node(key,label,x,y,280,'usecase',h=96)
c.node('smtp','«actor»\nSMTP-сервис',824,416,144,'process',h=96,size=14)
c.bottom=544
for k in ['setup','load','mail']:c.edge('operator',k,'plain')
c.edge('smtp','mail','plain')
c.notes[1]='GUI автоматически показывает прогресс. Разрыв линии на пересечении означает отсутствие соединения.'
c.sources=[src('Main'),src('gui/MailerApp')];emit(c)
c=Canvas('05b_usecase_mailing','Общие действия при рассылке','Детализация консольного и графического вариантов',1000,notes=['GUI использует загруженный непустой список; повторного чтения CSV в onSend нет.','Расшифровка credentials и чтение текста — общие действия.'],old=['usecase/5_usecase'],group='D2')
c.edge_svg.append('<rect x="16" y="88" width="968" height="460" rx="4" fill="none" stroke="#8a939c"/>')
c.edge_svg.append(c.text(32,104,'ServiceMailer',14,face='bold',fill=ACCENT))
for key,label,x,y in [('cli','Рассылка CLI',32,112),('gui','Рассылка GUI',728,112),('creds','Загрузить и расшифровать\nучётные данные',380,112),('csv','Прочитать и проверить\nCSV получателей',32,280),('body','Прочитать текст\nиз отдельного файла',380,280),('send','Отправить персональные\nписьма',728,280),('auth','Остановить рассылку\nпри отказе аутентификации',728,432)]:c.node(key,label,x,y,240,'usecase',h=100)
for a,b in [('cli','creds'),('gui','creds'),('cli','csv'),('cli','body'),('gui','body'),('cli','send'),('gui','send')]:c.edge(a,b,'include','«include»')
c.edge('auth','send','extend','«extend»',('top','bottom'))
c.notes.append('auth: AuthenticationFailedException. Разрыв на пересечении линий — без соединения.')
c.sources=[src('Main'),src('gui/MailerApp'),src('mail/MailingService')];c.bottom=max(c.bottom,548);emit(c)

# D3. Each side exit names an outcome of the depicted subalgorithm.
flow('06_flow_main','Выбор режима запуска',[
 ('start','Main.main(args)','term'),
 ('mode','Вывести сообщение старта; log INFO;\nвыбрать первый аргумент или пустую строку','process'),
 ('init','mode = --init?','decision',('setup','runSetup()\nНастройка credentials','ДА','pre')),
 ('gui','mode = --gui?','decision',('open','Открыть JavaFX\nчерез GuiLauncher','ДА','pre')),
 ('console','runMailing()\nКонсольная рассылка','pre'),
 ('end','Возврат из выбранного режима','term')],
 ['На двух проверках вниз идёт ветвь НЕТ. Неизвестный аргумент также выбирает console.','RuntimeException из выбранного режима: сообщение «Непредвиденная ошибка», log ERROR и завершение Main.'],['Main','gui/GuiLauncher'],['flow/6_flow_main'])
flow('07a_flow_cli_prepare','Подготовка консольной рассылки',[
 ('creds','Main.loadCredentials()\nСм. лист 13','pre'),
 ('ok','Credentials получены?','decision',('stop','Отмена\ncredentials == null','НЕТ')),
 ('read','CSV прочитан?','decision',('file','Ошибка чтения CSV\nПоказать причину;\nвозврат из runMailing','НЕТ')),
 ('list','Есть корректные\nполучатели?','decision',('empty','Нет корректных получателей\nРассылка отменена','НЕТ')),
 ('body','Текст письма\nзагружен?','decision',('bodyerr','IOException или пустой текст\nОшибка чтения файла\nВозврат из runMailing','НЕТ')),
 ('send','sendAll(recipients) → итоги\nОтправлено N из M','pre')],
 ['CSV читает RecipientReader.read; выводятся количества адресатов и ошибок. Текст читает MailingService.create.','Ошибки: catch IOException | IllegalArgumentException; FileErrors.describe(e). Пустой текст отклоняется.','Factory использует SMTP smtp.gmail.com:465.'],['Main','mail/MailingService','mail/MessageTemplate'],['flow/7_flow_mailing'])
flow('07b_flow_send_all','Цикл отправки и отказ аутентификации',[
 ('init','results = []; i = 0','process'),
 ('next','A: есть адресат?','decision',('return','Вернуть results','НЕТ')),
 ('one','sendOne(recipients[i])\nСм. лист 07c','pre',('auth','Отказ аутентификации:\nдобавить ошибки для текущего\nи оставшихся; вызвать listener;\nвернуть results','ОТКАЗ')),
 ('result','Добавить SendResult в results;\nвызвать listener.accept(result)','process'),
 ('delay','Если есть следующий получатель,\nвыполнить pause() на 2000 мс','process'),
 ('inc','i = i + 1; перейти к проверке A','process')],
 ['A: i < recipients.size(). AuthenticationFailedException завершает цикл через failRemaining.','failRemaining начинает с results.size(): текущий адресат с отказом также получает результат ошибки.','Обычная ошибка не завершает цикл. InterruptedException восстанавливает флаг; отмены цикла нет.'],['mail/MailingService'],['flow/7_flow_mailing'])
flow('07c_flow_send_one','Результат отправки одному получателю',[
 ('text','text = buildFor(recipient)','process'),
 ('try','SMTP-вызов\nбез ошибки?','decision',('error','Отказ аутентификации:\nпробросить исключение;\nдругая ошибка SMTP:\nрезультат с sent=false\nи текстом ошибки','НЕТ')),
 ('success','Log INFO\nSendResult(recipient, true, null)','term')],
 ['MailSender.send создаёт MIME-письмо UTF-8 и вызывает Transport.send. Отказ: AuthenticationFailedException.','Другой MessagingException → SendResult(recipient, false, e.getMessage()). sent=true не подтверждает Inbox.'],['mail/MailingService','mail/MailSender','mail/MessageTemplate'],['flow/7_flow_mailing'])
flow('08a_flow_setup_validate','Проверка данных первичной настройки',[
 ('input','Ввести email, пароль приложения,\nмастер-пароль и повтор','io'),
 ('email','Email корректен?','decision',('bademail','Отклонить настройку:\nнекорректный email','НЕТ')),
 ('pass','Пароль приложения не пуст?','decision',('badpass','Отклонить настройку:\nпустой пароль приложения','НЕТ')),
 ('len','Мастер-пароль длиной не менее 8?','decision',('short','Отклонить настройку:\nкороткий мастер-пароль','НЕТ')),
 ('equal','Два мастер-пароля совпали?','decision',('mismatch','Отклонить настройку:\nмастер-пароли не совпадают','НЕТ')),
 ('save','saveCredentials(new Credentials(...), master)\nСм. лист 08b','pre')],
 ['Email проверяет EmailValidator.isValid. Порядок проверок сохранён; первая ошибка выводится с log WARN.','После отклонения CredentialStore.save не вызывается, существующий файл не перезаписывается.'],['Main','validation/EmailValidator'],['flow/8_flow_setup'])
flow('08b_flow_credentials_save','Шифрование и сохранение credentials',[
 ('plain','username + "\\n" + password','process'),
 ('random','SecureRandom: salt 16 байт; IV 12 байт','process'),
 ('key','PBKDF2-HMAC-SHA256\n600 000 итераций → ключ AES 256 бит','process'),
 ('enc','AES/GCM/NoPadding\nшифртекст с тегом 128 бит','process'),
 ('save','Создать родительский каталог;\nзаписать Base64(salt | IV | ciphertext+tag)','io'),
 ('result','Сохранение\nуспешно?','decision',('error','Ошибка сохранения\nСообщение и log ERROR','НЕТ')),
 ('ok','Данные сохранены\nСообщение и log INFO','term')],
 ['В try Main.saveCredentials любой IOException/GeneralSecurityException сразу ведёт в «Ошибка сохранения».','Мастер-пароль в файл не записывается. Base64 — представление байтов, не алгоритм шифрования.'],['Main','crypto/CredentialStore','crypto/CryptoService'],['flow/8_flow_setup'])
flow('09a_flow_reader','Обход строк файла получателей',[
 ('read','Files.readAllLines(UTF-8);\nrecipients = []; errors = []; usedEmails = {}','process'),
 ('next','A: есть следующая строка?','decision',('done','Вернуть ReadResult\n(recipients, errors)','НЕТ')),
 ('strip','line = очередная строка.strip()','process'),
 ('skip','Пусто или\nзаголовок?','decision',('skipout','Перейти к A\nСтроку не разбирать','ДА')),
 ('parse','parseLine(line)\nСм. лист 09b','pre',('parseerr','Ошибка строки:\nerrors.add(номер + причина);\nперейти к A','ОШИБКА')),
 ('unique','Адрес ещё\nне встречался?','decision',('duplicate','Записать ошибку\nповторного адреса; перейти к A','НЕТ')),
 ('add','recipients.add(recipient); перейти к A','process')],
 ['Заголовок: i == 0 && line.equalsIgnoreCase("email;name"). A — следующая строка.','Новый адрес: usedEmails.add(email.toLowerCase()) == true. Ошибка строки: IllegalArgumentException.','IOException чтения файла передаётся вызывающему коду.'],['io/RecipientReader'],['flow/9_flow_reader'])
flow('09b_flow_parse_line','Разбор одной строки CSV',[
 ('split','parts = line.split(";", -1)','process'),
 ('two','Ровно два поля?','decision',('format','Ошибка формата:\nожидается email;имя','НЕТ')),
 ('trim','email = parts[0].strip();\nname = parts[1].strip()','process'),
 ('valid','Email корректен?','decision',('bad','Ошибка формата:\nнекорректный email','НЕТ')),
 ('name','name не пуст?','decision',('noname','Ошибка формата:\nне указано имя','НЕТ')),
 ('return','Вернуть new Recipient(email, name)','term')],
 ['parts.length == 2; split с -1 сохраняет пустые поля. Ошибка формата: IllegalArgumentException.','EmailValidator.isValid проверяет шаблон адреса. Существование ящика и дубликаты здесь не проверяются.'],['io/RecipientReader','validation/EmailValidator'],['flow/9_flow_reader'])
flow('10a_flow_gui_send','Проверки перед отправкой из GUI',[
 ('click','Нажата кнопка «Отправить»','term'),
 ('rows','rows не пуст?','decision',('empty','Сначала загрузите получателей\nВозврат из onSend','НЕТ')),
 ('creds','Credentials получены?','decision',('nocreds','Сообщение из loadCredentials\nВозврат из onSend','НЕТ')),
 ('body','Текст письма\nзагружен?','decision',('bodyerr','Ошибка чтения\nфайла письма\nПоказать причину;\nвозврат из onSend','НЕТ')),
 ('start','startMailing(service)\nСм. лист 10c','pre')],
 ['onSend использует rows и не перечитывает CSV. Credentials получает loadCredentials (лист 10b).','Текст читает MailingService.create. Catch: IOException | IllegalArgumentException, включая пустой текст.','Причина ошибки файла: FileErrors.describe(e).'],['gui/MailerApp','mail/MailingService'],['flow/10_flow_gui'])
flow('10b_flow_gui_credentials','Загрузка credentials в GUI',[
 ('input','Поле мастер-пароля не пусто?','decision',('empty','Введите мастер-пароль\nВернуть null','НЕТ')),
 ('exists','config/credentials.enc существует?','decision',('missing','Файл credentials не найден\nВыполните --init\nВернуть null','НЕТ')),
 ('load','try: store.load(masterPassword)\nСм. лист 13','pre',('bad','AEADBadTagException:\nНеверный мастер-пароль;\nдругая IO/security ошибка:\nОшибка чтения учётных данных','ОШИБКА','process')),
 ('clear','finally: очистить поле мастер-пароля','process'),
 ('ret','Вернуть Credentials при успехе,\nиначе null','term')],
 ['После исключения внутри try также выполняется finally, затем возвращается null.','На ранних ветвях «пусто» и «файл отсутствует» try/finally не достигнут; поле не очищается этой конструкцией.'],['gui/MailerApp','crypto/CredentialStore'],['flow/10_flow_gui'])
flow('10c_flow_gui_task','Фоновая рассылка и обновление GUI',[
 ('copy','Скопировать rows;\nустановить «Ожидает отправки»','process'),
 ('task','Создать Task; привязать progress;\nназначить onSucceeded/onFailed','process'),
 ('lock','Отключить две кнопки;\nстатус «Идёт рассылка…»','process'),
 ('run','Запустить daemon-поток mailing:\nservice.sendAll(recipients, listener)','pre'),
 ('notify','Каждый callback результата:\nupdateProgress; Platform.runLater(status)','process'),
 ('done','Task завершён\nбез исключения?','decision',('failure','onFailed:\nНепредвиденная ошибка;\nразблокировать кнопки','НЕТ')),
 ('finish','onSucceeded: Отправлено N из M;\nразблокировать кнопки','term')],
 ['Callback приходит также для адресатов, не отправленных после отказа аутентификации.','Task SUCCEEDED не означает N=M. Файловые поля и PasswordField кодом setControlsDisabled не блокируются.'],['gui/MailerApp','mail/MailingService'],['flow/10_flow_gui'])

c=Canvas('11_flow_legend','Условные обозначения','Общая легенда нового комплекта',1000,notes=['Метки ДА/НЕТ относятся к конкретной проверке; A означает переход к явно названной точке продолжения.','Цвет — дополнительное оформление проекта. Соответствие всего комплекта конкретному ГОСТ здесь не заявляется.'],old=['flow/11_flow_legend'],group='D3')
for k,label,x,y,kind in [('s','Начало / результат',32,112,'term'),('p','Действие',368,112,'process'),('d','Условие?',704,112,'decision'),('i','Ввод / вывод',32,336,'io'),('sub','Подалгоритм',368,336,'pre'),('e','Исход ветви / возврат',704,336,'term')]:c.node(k,label,x,y,264,kind)
c.edge('s','p',label='ПОТОК');emit(c)

# Supplements corresponding to previously hidden processing or concurrency.
flow('12a_flow_message_template','Чтение отдельного файла письма',[
 ('read','Прочитать отдельный файл\nFiles.readString(path, UTF-8)','io',('io','IOException\nПередать вызывающему коду','ОШИБКА')),
 ('trim','body = прочитанный текст.trim()','process'),
 ('empty','body не пуст?','decision',('emptyerr','Ошибка формата:\nфайл с текстом письма пуст','НЕТ')),
 ('template','Вернуть MessageTemplate(body)','term')],
 ['IOException и IllegalArgumentException передаются в Main.runMailing или MailerApp.onSend.','Персонализация выполняется позднее из sendOne: лист 12b.'],['mail/MessageTemplate'],[])
flow('12b_flow_personalize','Формирование персонального сообщения',[
 ('input','Получить Recipient(email, name)\nи body из объекта MessageTemplate','io'),
 ('greeting','Приветствие: «Добрый день, {name}!»','process'),
 ('build','buildFor(recipient): заменить {name}\nв приветствии именем получателя','process'),
 ('result','«Добрый день, имя!» + "\\n\\n" + body','term')],
 ['Каждый вызов buildFor формирует отдельный текст с именем текущего получателя.','Кодировка темы и MIME-текста UTF-8 устанавливается в MailSender.'],['mail/MessageTemplate','mail/MailSender'],[])
flow('13_flow_credentials_load','Чтение credentials и сообщения CLI',[
 ('exists','Main: файл credentials существует?','decision',('missing','Выполните настройку --init\nВернуть null','НЕТ')),
 ('master','Запросить мастер-пароль','io'),
 ('load','CredentialStore.load:\nчитать UTF-8, trim, decrypt (лист 14)','pre',('failure','AEADBadTagException:\nневерный пароль / файл повреждён;\nдругая IO/security ошибка:\nошибка чтения учётных данных','ОШИБКА')),
 ('split','plainText.split("\\n", 2):\nполучены две части?','decision',('structure','Неверная структура\nCLI обработает как\nошибку чтения','НЕТ')),
 ('ret','Вернуть Credentials(username, password)','term')],
 ['Неверная структура: GeneralSecurityException. Строка load объединяет вызов хранилища и catch в Main.','В GUI та же операция хранилища, но собственные сообщения и очистка поля: лист 10b.'],['Main','crypto/CredentialStore'],[])
flow('14_flow_crypto_decrypt','Расшифровка и проверка целостности',[
 ('base64','Base64 корректен?','decision',('format','Ошибка формата','НЕТ')),
 ('len','Не менее 44 байт?','decision',('short','Данные слишком короткие','НЕТ')),
 ('slice','Отделить salt[16], IV[12]\nи оставшийся ciphertext + tag','process'),
 ('key','Детерминированно получить ключ\nиз мастер-пароля и salt (PBKDF2)','process'),
 ('gcm','AES-GCM doFinal:\nтег подтверждён?','decision',('tag','AEADBadTagException\nПароль неверен или данные изменены','НЕТ')),
 ('return','Вернуть расшифрованную строку UTF-8','term')],
 ['Base64.decode и длина: ошибка оборачивается в GeneralSecurityException. 44 = salt[16] + IV[12] + tag[16].','Другие GeneralSecurityException также передаются вызывающему коду. Проверка структуры credentials выполняется выше.'],['crypto/CryptoService','crypto/CredentialStore'],[])
flow('16_flow_gui_load','Загрузка списка в таблицу GUI',[
 ('click','Нажата «Загрузить получателей»','term'),
 ('read','CSV прочитан?','decision',('error','Очистить rows; показать\nошибку чтения файла\nи её причину','НЕТ')),
 ('map','recipients.stream()\n.map(RecipientRow::new).toList()','process'),
 ('set','rows.setAll(...);\nпоказать число корректных строк и ошибок','process'),
 ('end','Таблица обновлена','term')],
 ['CSV читает RecipientReader.read(path). Ошибки строк не мешают загрузке корректных адресатов.','onLoad перехватывает IOException и выводит FileErrors.describe(e). InvalidPathException не перехватывается.'],['gui/MailerApp','io/RecipientReader','io/FileErrors'],[])

c=Canvas('15_sequence_gui_threads','Потоки при отправке из GUI','Последовательность вызовов и уведомлений',1000,notes=['UI — JavaFX Application Thread; Task.call и sendAll работают в daemon-потоке mailing.','Развёртка одного callback; listener вызывается также для результатов failRemaining.'],sources=[src('gui/MailerApp'),src('mail/MailingService')],group='Дополнение')
lifelines=[('UI: MailerApp',100),('Task',300),('MailingService',500),('Platform',700),('RecipientRow',900)]
for i,(label,x)in enumerate(lifelines):
 c.node(str(i),label,x-84,112,168,h=60,size=14)
 c.edge_svg.append(f'<line x1="{x}" x2="{x}" y1="172" y2="532" stroke="{MUTED}" stroke-dasharray="5 5"/>')
msgs=[(0,1,216,'thread.start()','async'),(1,2,252,'sendAll(...)','flow'),(2,1,288,'listener(result)','flow'),(1,3,324,'runLater(...)','flow'),(3,0,360,'Runnable в UI','async'),(0,4,396,'status.set(...)','flow'),(2,1,432,'List<SendResult>','return'),(1,0,468,'Worker event','async')]
for a,b,y,label,kind in msgs:
 x1=lifelines[a][1];x2=lifelines[b][1]; dash=' stroke-dasharray="6 4"'if kind=='return'else'';marker='open'if kind in ('async','return')else'arrow'
 c.edge_svg.append(f'<path d="M {x1} {y} H {x2}" fill="none" stroke="{MUTED}" stroke-width="1.5"{dash} marker-end="url(#{marker})"/>')
 c.edge_svg.append(c.text((x1+x2)/2,y-14,label,14,'middle','mono'))
c.bottom=544;c.notes=['Task.call/sendAll: поток mailing. UI/status.set: JavaFX Application Thread.','В listener вызывается updateProgress; runLater ставит изменение status в очередь UI.','Worker event вызывает onSucceeded/onFailed; показан один callback результата.'];emit(c)
c=Canvas('17_crypto_file_format','Формат зашифрованного файла','Представление байтов до кодирования Base64',1000,notes=['Прямоугольники показывают порядок полей, а не масштаб их длины. Размер ciphertext зависит от исходного текста.','Cipher.doFinal в режиме шифрования возвращает ciphertext вместе с тегом. Base64 кодирует весь объединённый массив.','Salt и IV не являются паролями. Без мастер-пароля ключ заново получить нельзя.'],sources=[src('crypto/CryptoService')],group='Дополнение')
for k,label,x,w in [('salt','salt\n16 байт\n[0..15]',32,208),('iv','IV\n12 байт\n[16..27]',272,208),('cipher','ciphertext\nпеременная длина\n[28..N−17]',512,208),('tag','GCM tag\n16 байт\n[N−16..N−1]',752,216)]:c.node(k,label,x,144,w,h=132,size=16)
c.node('encode','Base64(salt | IV | ciphertext | tag)\n→ config/credentials.enc',200,376,600,'io',h=96)
c.edge_svg.append(f'<path d="M 32 288 V 308 H 968 V 288" fill="none" stroke="{MUTED}" stroke-width="1.5"/>')
c.edge_svg.append(f'<path d="M 500 308 V 376" fill="none" stroke="{MUTED}" stroke-width="1.5" marker-end="url(#arrow)"/>');emit(c)

def finish():
    manifest={'project':'ServiceMailer','source_commit':subprocess.check_output(['git','-C',str(PROJECT),'rev-parse','HEAD'],text=True).strip(),'style':{'paper':'#ffffff','ink':INK,'accent':ACCENT,'font_source':'system','font_names':['Arial','Times New Roman','Courier New'],'source':'User selected academic white/black/navy in chat','size':'fit; 720 units at 170 mm or 1000 units at 250 mm'},'source_hashes':{str(p.relative_to(PROJECT)):hashlib.sha256(p.read_bytes()).hexdigest()for p in (PROJECT/'src/main/java').rglob('*.java')},'diagrams':MANIFEST}
    (OUT/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2))
    (OUT/'_source/class-model.json').write_text(json.dumps(C,ensure_ascii=False,indent=2))
    rows=[]
    for m in MANIFEST:
        s=m['id'];rows.append(f'<tr><td>{esc(m["group"])}</td><td><a href="html/{s}.html">{s}</a></td><td>{esc(m["title"])}</td><td><a href="svg/{s}.svg">SVG</a> · <a href="png/{s}.png">PNG</a></td><td>{"A4 dọc"if m["width"]==720 else"A4 ngang"}</td></tr>')
    index='''<!DOCTYPE html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>ServiceMailer — diagrams_2</title><style>body{font:16px/1.5 Arial,sans-serif;color:#111;max-width:1180px;margin:36px auto;padding:0 24px}h1,h2{font-family:Georgia,serif}a{color:#174a70}table{border-collapse:collapse;width:100%}td,th{padding:10px 12px;border-bottom:1px solid #ccd3d9;text-align:left}th{background:#edf3f7}.scroll{overflow:auto}code{font-size:14px}</style></head><body><h1>ServiceMailer — bộ sơ đồ diagrams_2</h1><p>Bản vẽ lại bám mã nguồn hiện tại. Bộ diagrams cũ và mã Java được giữ nguyên. Hình dùng nền trắng, chữ đen và xanh đậm; không có tài khoản hay mật khẩu thật.</p><p>Bản lớp đầy đủ được tách thành 01a–01g để in được. Xem 02–04 để nối các quan hệ giữa lớp. Chọn A4 dọc hoặc ngang như cột cuối, in 100%; dùng SVG trong Word để giữ nét. PNG là bản xuất phục vụ chèn hình.</p><p><a href="README.txt">Hướng dẫn và mapping bộ cũ → mới</a> · <a href="manifest.json">Nguồn đối chiếu và kích thước</a></p><div class="scroll"><table><thead><tr><th>Nhóm</th><th>Mã hình</th><th>Nội dung tiếng Nga</th><th>Bản xuất</th><th>Khổ in</th></tr></thead><tbody>'''+''.join(rows)+'</tbody></table></div></body></html>'
    index=index.replace('<p><a href="README.txt">','<p><a href="ServiceMailer_Diagrams_2_A4.pdf">Bản PDF A4 — toàn bộ 33 hình</a> · <a href="PROGRESS.txt">Tiến độ và kết quả kiểm tra</a></p><p><a href="README.txt">')
    (OUT/'index.html').write_text(index)
    readme='''SERVICE MAILER — DIAGRAMS_2\n\nPhong cách đã được người dùng chọn: trắng, đen, xanh đậm. Bộ cũ không bị ghi đè.\n\nMAPPING\n0_class_overview -> 00_package_overview và 02–04 (phân biệt package/quan hệ lớp).\n1_class_full -> atlas 01a–01g: đủ 17 lớp ứng dụng, mọi thành viên khai báo tường minh; không liệt kê thành viên Java tự sinh.\n2_class_gui -> 01a, 01b, 01f và 02.\n3_class_mail_model -> 01c, 01f, 01g và 03.\n4_class_crypto_io -> 01d, 01e và 04.\n5_usecase -> 05a mục tiêu và 05b các bước chung; không dùng luồng giao thư bên ngoài như chức năng app.\n6_flow_main -> 06.\n7_flow_mailing -> 07a–07c; bổ sung 12–14 giải thích các thao tác bị ẩn.\n8_flow_setup -> 08a–08b.\n9_flow_reader -> 09a–09b.\n10_flow_gui -> 10a–10c; thêm 15 và 16.\n11_flow_legend -> 11, bố cục nhiều hàng.\nThêm 17: định dạng salt/IV/ciphertext/tag, không vẽ sai tỷ lệ byte.\n\nPHẠM VI\nCác sơ đồ phản ánh mã hiện tại, không thêm chức năng xử lý lỗi mà source chưa có. Khả năng lỗi InvalidPathException của GUI và hành vi không dừng sau InterruptedException được ghi rõ. Không có kiểm thử gửi thư mới hoặc bằng chứng Inbox trong bộ này. Không tự tuyên bố phù hợp toàn bộ ГОСТ.\nCác view UML có phạm vi chọn lọc, không phải mọi dependency đều được vẽ trong một hình. Các thành viên được ghi đầy đủ ở atlas; các view quan hệ chỉ chọn một số operation. Các trường record là private final; readOnly không có nghĩa List bất biến sâu.\n\nTỆP\nhtml/: nguồn tự chứa, có thể mở offline; svg/: vector; png/: ảnh 300 dpi ở kích thước in dự kiến.\n_source/: chương trình dựng hình và dữ liệu lớp, có thể sửa để tạo lại. manifest.json chứa ánh xạ source và mã băm.\nqa/: kết quả kiểm tra cấu trúc, hình học và các ghi chú xác minh.\n\nIN\nCanvas dọc rộng 170 mm; ngang rộng 250 mm. Đặt đúng hướng A4 theo index. Lề theo yêu cầu báo cáo 30/10/20/20 mm. Cỡ nhỏ nhất 14 đơn vị tương đương ít nhất 9,37 pt ở kích thước này. Không ép hình ngang vào bề rộng trang dọc.\n\nTẠO LẠI\nChạy _source/build_diagrams.py bằng Python có Pillow. Chạy export_svg.py của diagram-design cho từng HTML với --system-fonts; rasterize SVG bằng renderer có hỗ trợ font Cyrillic. Không cần chạy lại chương trình Java.\n'''
    readme=readme.replace('01a, 01b, 01f','01a, 01b1/01b2, 01f')
    readme+='\nBẢN XEM GỘP\nServiceMailer_Diagrams_2_A4.pdf: 33 trang, một hình mỗi trang, có mục lục điều hướng PDF. Các trang ngang cần giữ nguyên hướng khi chèn vào báo cáo.\n\nFONT VÀ DỰNG LẠI\nBản xuất hiện tại dùng Arial, Times New Roman, Courier New từ hệ thống macOS. HTML/SVG cần các font này hoặc font thay thế tương thích. PDF nhúng font dùng để xem/in ổn định. Chương trình dựng/kết xuất đang trỏ tới bộ công cụ và font trên máy này; cần chỉnh đường dẫn khi chuyển máy.\n'
    (OUT/'README.txt').write_text(readme)
finish()
