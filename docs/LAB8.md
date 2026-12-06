# №8 зертханалық жұмыс — 15 тапсырма
Жоба: HistoryQuest. Төмендегі нұсқаулық нақты орындау мен дәлел жинауға арналған; орындалмаған сыртқы әрекеттер нәтиже ретінде көрсетілмейді.

1. Аудит: 5 кезең, SQLite, камера, сенсор, хабарландыру, прогресс және нәтижелерді тексер. API 24, 33, 37 құрылғыларында сына. POST_NOTIFICATIONS рұқсаты, камера optional. AndroidX және Material лицензияларын тексер (Apache-2.0). Құпияларды git-ке қоспа. Скрин: тест және merged manifest.
2. SemVer: MAJOR — үйлесімсіз өзгеріс, MINOR — жаңа функция, PATCH — түзету. versionCode = major*10000+minor*100+patch (minor/patch 0–99). Бастапқы commit-ке v0.1.0, тексерілген релизге v1.0.0 тегін қой. Скрин: git tag.
3. Build Variants: debug, staging, release. Debug/staging ID суффикстері бар. Жоба офлайн болғандықтан API URL қолданылмайды; бөлек иконкалар әлі қосылмаған. Скрин: Build Variants.
4. Терминал: `gradlew.bat assembleRelease -PnoOptimize` — APK өлшемін жаз және бөлек көшір. `gradlew.bat clean assembleRelease` — қайта өлше. mapping.txt: app/build/outputs/mapping/release/. WebView кезеңдерін тексер. AGP 9.4 optimization DSL сақталған; нақты resource shrinking нәтижесін build log арқылы тексер.
5. Android Studio > Build > Generate Signed Bundle/APK > Create new. Keystore D:/keys/historyquest.jks. signing.properties.example көшіріп signing.properties деп ата, өз мәндеріңді енгіз. Upload key жүктеуді растайды, app signing key пайдаланушыға берілетін APK-ға қол қояды. Upload key қалпына келтіруге болады; тікелей APK қолтаңба кілтін жоғалтсаң жаңарту қиындайды. Шифрланған резервтік көшірме жаса.
6. `gradlew.bat assembleRelease bundleRelease`. APK: app/build/outputs/apk/release; AAB: app/build/outputs/bundle/release. APK тікелей орнатылады, AAB дүкенге арналған. `adb install -r <signed-apk-path>` немесе телефонға көшіріп, сол файл менеджеріне белгісіз қолданбаларды орнатуға рұқсат бер. AAB тікелей орнатылмайды. Скрин: файлдар және іске қосылған қосымша.
7. GitHub Desktop арқылы репозиторий жаса, push жаса, Releases > Draft a new release > v1.0.0, APK/AAB жүкте. Нақты URL мен скринді есепке қос.
8. store-assets және docs ішіндегі материалдар дайын. 4 нақты скрин, жас рейтингі, жария privacy URL және Data Safety формасы қажет. GitHub Pages арқылы privacy мәтінін жариялауға болады.
9. CHANGELOG.md және екі тілдегі мәтін дайын.
10. CI: .github/workflows/ci.yml. Push/PR кейін Actions-та build, Android Lint, unit test, APK artifact тексер. Нақты жасыл нәтиже скринін ал.
11. GitHub Settings > Secrets and variables > Actions: KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes('D:\\keys\\historyquest.jks'))`. Settings > Environments > production: required reviewer (қолжетімді болса). Тег push жаса. Internal artifact кейін production approval, GitHub Release. Бұл Google Play трегіне жүктеу емес; Play үшін бөлек аккаунт пен publisher credentials керек.
12. Staged rollout: 1→10→50→100%; жабық тест — таңдалған топ, толық шығару — барлығы. GitHub Releases пайыздық rollout қолдамайды. Play Console арқылы ғана нақты баптау; crash-free <99%, ANR >0.5%, рейтингтің 0.5 төмендеуі — ұсынылған тоқтату критерийлері.
13. Firebase Console > Add Android app (release ID com.example.historyquest), google-services.json, Crashlytics және Analytics SDK-ларын ресми нұсқаулықпен қос. Тек staging-де тест crash жаса. Console-да crash және mapping арқылы stack trace тексер. Екі alert: жаңа critical issue, crash-free төмендеуі (қолжетімді құралдармен). Android Vitals тек Play деректерімен. Бұл интеграция әлі жасалмаған.
14. 1.1.0/10100 — жаңа функция және түзету; 1.2.0/10200 — тест арнасында ғана ақау симуляциясы; 1.2.1/10201 — hotfix. Нақты өзгерістерді commit жаса, rollout тоқтат, уақытты тірке. Төмен versionCode жаңарту ретінде орнатылмайды; feature flags, remote config, in-app updates балама. Нақты релиздер әлі шығарылмаған.
15. GitHub Issues: тест bug (P1, жауап 4 сағат), feature (P3, 3 күн), question (P2, 1 күн). Екі тест пікірге жауап үлгісі: «Қатені хабарлағаныңызға рақмет, тексереміз»; «Ұсынысыңыз қабылданды, келесі нұсқаға қараймыз». minSdk 24; ай сайын dependency аудит, тоқсан сайын жаңарту, жыл сайын targetSdk тексеру. LTS 12 ай, EOL алдын ала 90 күн хабарлау. Keystore және repo шифрланған backup. Инцидент: анықтау, оқшаулау, түзету, тексеру, хабарлау. Нақты issues/reviews әлі жарияланбаған.

## Бақылау сұрақтары
1. CI кодты автоматты жинайды және тексереді; CD жеткізуді/жариялауды автоматтандырады.
2. SemVer өзгеріс сипатын білдіреді; versionName пайдаланушыға көрінеді, versionCode жаңарту ретін анықтайды.
3. Қолтаңба автор мен жаңарту тұтастығын растайды; mapping обфускацияланған stack trace-ті қалпына келтіреді.
4. Staged rollout — біртіндеп тарату; hotfix — шұғыл түзету.
5. Төмен versionCode жаңарту болмайды; жоғары кодты түзетілген релиз, feature flags және remote config қолданылады.
6. Қажетті рұқсаттар ғана, privacy policy, Data Safety, рейтинг және дүкен талаптарына сәйкес материалдар.
