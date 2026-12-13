package io.github.p5rrecomp

import java.util.Locale

/**
 * Localized UI copy in the device language (Spanish, English, French, German, Italian,
 * Portuguese, Japanese, Korean, Simplified/Traditional Chinese; English fallback).
 */
object Lang {
    private val COLUMNS = arrayOf("fr", "de", "it", "pt", "ja", "ko", "zh-Hans", "zh-Hant")
    private val TABLE = HashMap<String, Array<String>>()

    fun device(): String {
        val l = Locale.getDefault()
        val lang = l.language
        if (lang == "zh") {
            val script = l.script
            val country = l.country
            val traditional = script == "Hant" || (script.isEmpty() && (country == "TW" || country == "HK" || country == "MO"))
            return if (traditional) "zh-Hant" else "zh-Hans"
        }
        if (lang == "es" || lang == "en") return lang
        for (c in COLUMNS) if (c == lang) return c
        return "en"
    }

    fun t(spanish: String, english: String): String {
        val dev = device()
        if (dev == "es") return spanish
        if (dev == "en") return english
        val row = TABLE[english] ?: return english
        val idx = COLUMNS.indexOf(dev)
        return if (idx in row.indices) row[idx] else english
    }

    internal fun allEntries(): Map<String, Array<String>> = TABLE
    internal fun columnCount(): Int = COLUMNS.size

    fun f(spanish: String, english: String, vararg args: Any?): String =
        String.format(Locale.getDefault(), t(spanish, english), *args)

    private fun put(english: String, vararg others: String) {
        require(others.size == COLUMNS.size) { english }
        TABLE[english] = arrayOf(*others)
    }

    init {

        // Options
        put("Resolution", "Résolution", "Auflösung", "Risoluzione", "Resolução", "解像度", "해상도", "分辨率", "解析度")
        put("Interface", "Interface", "Benutzeroberfläche", "Interfaccia", "Interface", "インターフェース", "인터페이스",
                "界面", "介面")
        put("720p (faster)", "720p (plus rapide)", "720p (schneller)", "720p (più veloce)", "720p (mais rápida)",
                "720p（高速）", "720p (더 빠름)", "720p（更快）", "720p（較快）")
        put("1080p (sharp text)", "1080p (texte net)", "1080p (scharfer Text)", "1080p (testo nitido)",
                "1080p (texto nítido)", "1080p（くっきりした文字）", "1080p (선명한 텍스트)", "1080p（文字清晰）",
                "1080p（文字清晰）")
        put("Graphics", "Graphismes", "Grafik", "Grafica", "Gráficos", "グラフィック", "그래픽", "画质", "畫質")
        put("Low", "Bas", "Niedrig", "Bassa", "Baixo", "低", "낮음", "低", "低")
        put("Medium", "Moyens", "Mittel", "Media", "Médio", "中", "중간", "中", "中")
        put("High", "Élevés", "Hoch", "Alta", "Alto", "高", "높음", "高", "高")
        put("Frame rate", "Images par seconde", "Bildrate", "Fotogrammi al secondo", "Quadros por segundo",
                "フレームレート", "프레임 레이트", "帧率", "影格率")
        put("60 fps (experimental)", "60 fps (expérimental)", "60 fps (experimentell)", "60 fps (sperimentale)",
                "60 fps (experimental)", "60 fps（実験的）", "60 fps (실험적)", "60 fps（实验性）", "60 fps（實驗性）")
        put("Shadows", "Ombres", "Schatten", "Ombre", "Sombras", "影", "그림자", "阴影", "陰影")
        put("Shadow quality", "Qualité des ombres", "Schattenqualität", "Qualità delle ombre", "Qualidade das sombras",
                "影の品質", "그림자 품질", "阴影质量", "陰影品質")
        put("Low (0.5x - best performance)", "Basse (0.5x - meilleures performances)", "Niedrig (0.5x - beste Leistung)",
                "Bassa (0.5x - prestazioni migliori)", "Baixa (0.5x - melhor desempenho)", "低 (0.5x - 高性能)",
                "낮음 (0.5x - 최고 성능)", "低（0.5x - 最佳性能）", "低（0.5x - 最佳效能）")
        put("Original (1.0x)", "Originale (1.0x)", "Original (1.0x)", "Originale (1.0x)", "Original (1.0x)",
                "オリジナル (1.0x)", "원본 (1.0x)", "原始（1.0x）", "原始（1.0x）")
        put("Off", "Désactivé", "Aus", "Disattivato", "Desativado", "オフ", "끔", "关", "關")
        put("Fullscreen (stretch)", "Plein écran (étirer)", "Vollbild (strecken)", "Schermo intero (allarga)", "Tela cheia (esticar)", "\u5168\u753b\u9762\uff08\u5f15\u304d\u4f38\u3070\u3057\uff09", "\uc804\uccb4 \ud654\uba74 (\ub298\uc774\uae30)", "\u5168\u5c4f\uff08\u62c9\u4f38\uff09", "\u5168\u87a2\u5e55\uff08\u62c9\u4f38\uff09")
        put("Super resolution (FSR 1.0)", "Super-résolution (FSR 1.0)", "Superauflösung (FSR 1.0)",
                "Super risoluzione (FSR 1.0)", "Super resolução (FSR 1.0)", "超解像（FSR 1.0）",
                "초해상도 (FSR 1.0)", "超分辨率（FSR 1.0）", "超解析度（FSR 1.0）")
        put("On", "Activé", "An", "Attivato", "Ativado", "オン", "켬", "开", "開")
        put("FPS counter", "Compteur de FPS", "FPS-Anzeige", "Contatore FPS", "Contador de FPS", "FPS表示", "FPS 표시",
                "帧率显示", "FPS 顯示")
        put("On-screen controls", "Commandes tactiles", "Touch-Steuerung", "Comandi touch", "Controles na tela",
                "タッチ操作", "터치 컨트롤", "触屏按键", "觸控按鍵")
        put("Button size", "Taille des boutons", "Tastengröße", "Dimensione dei pulsanti", "Tamanho dos botões",
                "ボタンの大きさ", "버튼 크기", "按键大小", "按鍵大小")
        put("Small", "Petite", "Klein", "Piccola", "Pequeno", "小", "작게", "小", "小")
        put("Normal", "Normale", "Normal", "Normale", "Normal", "標準", "보통", "标准", "標準")
        put("Large", "Grande", "Groß", "Grande", "Grande", "大", "크게", "大", "大")
        put("Button opacity", "Opacité des boutons", "Deckkraft der Tasten", "Opacità dei pulsanti",
                "Opacidade dos botões", "ボタンの不透明度", "버튼 불투명도", "按键不透明度", "按鍵不透明度")
        put("Controls position", "Position des commandes", "Position der Steuerung", "Posizione dei comandi",
                "Posição dos controles", "操作ボタンの配置", "컨트롤 위치", "按键位置", "按鍵位置")
        put("Move", "Déplacer", "Verschieben", "Sposta", "Mover", "移動", "이동", "移动", "移動")
        put("Saves", "Sauvegardes", "Spielstände", "Salvataggi", "Jogos salvos", "セーブデータ", "저장 데이터", "存档",
                "存檔")
        put("Import", "Importer", "Importieren", "Importa", "Importar", "インポート", "가져오기", "导入", "匯入")
        put("Export", "Exporter", "Exportieren", "Esporta", "Exportar", "エクスポート", "내보내기", "导出", "匯出")
        // Status and the play button
        put("All-files access is needed to read the game data.",
                "L'accès à tous les fichiers est nécessaire pour lire les données du jeu.",
                "Für die Spieldaten wird Zugriff auf alle Dateien benötigt.",
                "Serve l'accesso a tutti i file per leggere i dati del gioco.",
                "É preciso o acesso a todos os arquivos para ler os dados do jogo.",
                "ゲームデータを読み込むには、すべてのファイルへのアクセス許可が必要です。",
                "게임 데이터를 읽으려면 모든 파일 액세스 권한이 필요합니다.",
                "需要“所有文件访问权限”才能读取游戏数据。",
                "需要「所有檔案存取權」才能讀取遊戲資料。")
        put("Grant access", "Autoriser l'accès", "Zugriff erlauben", "Concedi l'accesso", "Permitir acesso",
                "アクセスを許可", "액세스 허용", "授予权限", "授予權限")
        put("No game data found in Internal storage/%s (exefs, extract, spirv) from your own copy of the game.",
                "Aucune donnée de jeu dans Stockage interne/%s (exefs, extract, spirv) issue de votre propre copie du jeu.",
                "Keine Spieldaten in Interner Speicher/%s (exefs, extract, spirv) aus deiner eigenen Kopie des Spiels.",
                "Nessun dato di gioco in Memoria interna/%s (exefs, extract, spirv) dalla tua copia del gioco.",
                "Nenhum dado do jogo em Armazenamento interno/%s (exefs, extract, spirv) da sua própria cópia do jogo.",
                "内部ストレージ/%s に、ご自身のゲームから用意したデータ（exefs、extract、spirv）が見つかりません。",
                "내부 저장소/%s 에서 본인 소유 게임의 데이터(exefs, extract, spirv)를 찾을 수 없습니다.",
                "在 内部存储/%s 中找不到从你自己的游戏副本准备的数据（exefs、extract、spirv）。",
                "在 內部儲存空間/%s 中找不到從你自己的遊戲副本準備的資料（exefs、extract、spirv）。")
        put("Internal storage/%s/exefs/main is not Persona 5 Royal 1.0.0 (build %s). Copy the exefs of the base game, without the update.",
                "Stockage interne/%s/exefs/main n'est pas Persona 5 Royal 1.0.0 (build %s). Copiez l'exefs du jeu de base, sans la mise à jour.",
                "Interner Speicher/%s/exefs/main ist nicht Persona 5 Royal 1.0.0 (Build %s). Kopiere das exefs des Grundspiels, ohne das Update.",
                "Memoria interna/%s/exefs/main non è Persona 5 Royal 1.0.0 (build %s). Copia l'exefs del gioco base, senza l'aggiornamento.",
                "Armazenamento interno/%s/exefs/main não é Persona 5 Royal 1.0.0 (build %s). Copie o exefs do jogo base, sem a atualização.",
                "内部ストレージ/%s/exefs/main は Persona 5 Royal 1.0.0 ではありません（ビルド %s）。アップデートを含まない本体の exefs をコピーしてください。",
                "내부 저장소/%s/exefs/main 은(는) Persona 5 Royal 1.0.0 이 아닙니다(빌드 %s). 업데이트가 없는 기본 게임의 exefs 를 복사하세요.",
                "内部存储/%s/exefs/main 不是 Persona 5 Royal 1.0.0（版本 %s）。请复制不含更新的本体游戏的 exefs。",
                "內部儲存空間/%s/exefs/main 不是 Persona 5 Royal 1.0.0（版本 %s）。請複製不含更新的本體遊戲的 exefs。")
        put("Look again", "Chercher à nouveau", "Erneut suchen", "Cerca di nuovo", "Procurar de novo", "再検索",
                "다시 찾기", "重新查找", "重新尋找")
        put("Data ready: %s", "Données prêtes : %s", "Daten bereit: %s", "Dati pronti: %s", "Dados prontos: %s",
                "データ準備完了：%s", "데이터 준비됨: %s", "数据就绪：%s", "資料就緒：%s")
        put("Play", "Jouer", "Spielen", "Gioca", "Jogar", "プレイ", "플레이", "开始游戏", "開始遊戲")
        // Saves
        put("Import saves", "Importer des sauvegardes", "Spielstände importieren", "Importa salvataggi",
                "Importar jogos salvos", "セーブデータのインポート", "저장 데이터 가져오기", "导入存档", "匯入存檔")
        put("Pick a ZIP file or a folder with Persona 5 Royal saves (the DATA01, DATA02... and SYSTEM folders, as JKSV or "
                        + "Checkpoint export them, or the ZIP the Export button makes). Your current saves are copied "
                        + "aside first.",
                "Choisissez un fichier ZIP ou un dossier avec des sauvegardes de Persona 5 Royal (les dossiers DATA01, "
                        + "DATA02... et SYSTEM, tels que JKSV ou Checkpoint les exportent, ou le ZIP créé par le bouton "
                        + "Exporter). Vos sauvegardes actuelles sont copiées à part avant.",
                "Wähle eine ZIP-Datei oder einen Ordner mit Spielständen von Persona 5 Royal (die Ordner DATA01, "
                        + "DATA02... und SYSTEM, wie JKSV oder Checkpoint sie exportieren, oder die ZIP-Datei der "
                        + "Exportieren-Taste). Deine aktuellen Spielstände werden vorher gesichert.",
                "Scegli un file ZIP o una cartella con salvataggi di Persona 5 Royal (le cartelle DATA01, DATA02... e "
                        + "SYSTEM, come le esportano JKSV o Checkpoint, o lo ZIP creato dal pulsante Esporta). Prima "
                        + "viene fatta una copia dei salvataggi attuali.",
                "Escolha um arquivo ZIP ou uma pasta com jogos salvos de Persona 5 Royal (as pastas DATA01, DATA02... e "
                        + "SYSTEM, como o JKSV ou o Checkpoint exportam, ou o ZIP que o botão Exportar cria). Antes, é "
                        + "feita uma cópia dos seus jogos salvos atuais.",
                "Persona 5 Royal のセーブデータが入った ZIP ファイルまたはフォルダを選んでください（JKSV や Checkpoint "
                        + "が書き出す DATA01、DATA02…と SYSTEM フォルダ、またはエクスポートボタンで作った ZIP）。"
                        + "先に現在のセーブデータのコピーを取ります。",
                "Persona 5 Royal 저장 데이터가 든 ZIP 파일이나 폴더를 선택하세요 (JKSV나 Checkpoint가 내보내는 DATA01, "
                        + "DATA02... 및 SYSTEM 폴더, 또는 내보내기 버튼으로 만든 ZIP). 먼저 현재 저장 데이터를 따로 "
                        + "복사해 둡니다.",
                "请选择包含 Persona 5 Royal 存档的 ZIP 文件或文件夹（JKSV 或 Checkpoint 导出的 DATA01、DATA02… 和 "
                        + "SYSTEM 文件夹，或“导出”按钮生成的 ZIP）。会先备份你当前的存档。",
                "請選擇包含 Persona 5 Royal 存檔的 ZIP 檔案或資料夾（JKSV 或 Checkpoint 匯出的 DATA01、DATA02… 和 "
                        + "SYSTEM 資料夾，或「匯出」按鈕產生的 ZIP）。會先備份你目前的存檔。")
        put("ZIP file", "Fichier ZIP", "ZIP-Datei", "File ZIP", "Arquivo ZIP", "ZIP ファイル", "ZIP 파일", "ZIP 文件",
                "ZIP 檔案")
        put("Folder", "Dossier", "Ordner", "Cartella", "Pasta", "フォルダ", "폴더", "文件夹", "資料夾")
        put("Cancel", "Annuler", "Abbrechen", "Annulla", "Cancelar", "キャンセル", "취소", "取消", "取消")
        put("No saves found", "Aucune sauvegarde trouvée", "Keine Spielstände gefunden", "Nessun salvataggio trovato",
                "Nenhum jogo salvo encontrado", "セーブデータが見つかりません", "저장 데이터를 찾을 수 없음", "未找到存档",
                "找不到存檔")
        put("No Persona 5 Royal saves there: look for the DATA01, DATA02... or SYSTEM folders.",
                "Aucune sauvegarde de Persona 5 Royal ici : cherchez les dossiers DATA01, DATA02... ou SYSTEM.",
                "Dort sind keine Spielstände von Persona 5 Royal: suche die Ordner DATA01, DATA02... oder SYSTEM.",
                "Lì non ci sono salvataggi di Persona 5 Royal: cerca le cartelle DATA01, DATA02... o SYSTEM.",
                "Não há jogos salvos de Persona 5 Royal aí: procure as pastas DATA01, DATA02... ou SYSTEM.",
                "そこには Persona 5 Royal のセーブデータがありません。DATA01、DATA02…または SYSTEM フォルダを探してください。",
                "그곳에는 Persona 5 Royal 저장 데이터가 없습니다. DATA01, DATA02... 또는 SYSTEM 폴더를 찾으세요.",
                "那里没有 Persona 5 Royal 的存档：请找 DATA01、DATA02… 或 SYSTEM 文件夹。",
                "那裡沒有 Persona 5 Royal 的存檔：請找 DATA01、DATA02… 或 SYSTEM 資料夾。")
        put("system settings only", "réglages système uniquement", "nur Systemeinstellungen",
                "solo impostazioni di sistema", "apenas configurações do sistema", "システム設定のみ", "시스템 설정만",
                "仅系统设置", "僅系統設定")
        put("slots %s", "emplacements %s", "Plätze %s", "slot %s", "espaços %s", "スロット %s", "슬롯 %s", "存档位 %s",
                "存檔位 %s")
        put("\n\nYour previous saves are in user/%s.", "\n\nVos sauvegardes précédentes sont dans user/%s.",
                "\n\nDeine bisherigen Spielstände liegen in user/%s.", "\n\nI salvataggi precedenti sono in user/%s.",
                "\n\nSeus jogos salvos anteriores estão em user/%s.", "\n\n以前のセーブデータは user/%s にあります。",
                "\n\n이전 저장 데이터는 user/%s 에 있습니다.", "\n\n你之前的存档在 user/%s。", "\n\n你之前的存檔在 user/%s。")
        put("Saves imported", "Sauvegardes importées", "Spielstände importiert", "Salvataggi importati",
                "Jogos salvos importados", "セーブデータをインポートしました", "저장 데이터를 가져왔습니다", "存档已导入",
                "存檔已匯入")
        put("%d files (%s). Open them from Load Game.", "%d fichiers (%s). Ouvrez-les depuis Charger.",
                "%d Dateien (%s). Öffne sie über Laden.", "%d file (%s). Aprili da Carica partita.",
                "%d arquivos (%s). Abra-os em Carregar jogo.", "%d 個のファイル（%s）。ロードから開いてください。",
                "파일 %d개 (%s). 불러오기에서 여세요.", "%d 个文件（%s）。请从“读取存档”打开。",
                "%d 個檔案（%s）。請從「讀取存檔」開啟。")
        put("Import failed", "Échec de l'importation", "Import fehlgeschlagen", "Importazione non riuscita",
                "Falha na importação", "インポートできませんでした", "가져오기 실패", "导入失败", "匯入失敗")
        put("No saves", "Aucune sauvegarde", "Keine Spielstände", "Nessun salvataggio", "Nenhum jogo salvo",
                "セーブデータなし", "저장 데이터 없음", "没有存档", "沒有存檔")
        put("There are no saves yet.", "Il n'y a pas encore de sauvegarde.", "Es gibt noch keine Spielstände.",
                "Non ci sono ancora salvataggi.", "Ainda não há jogos salvos.", "まだセーブデータがありません。",
                "아직 저장 데이터가 없습니다.", "还没有存档。", "還沒有存檔。")
        put("Saves exported", "Sauvegardes exportées", "Spielstände exportiert", "Salvataggi esportati",
                "Jogos salvos exportados", "セーブデータをエクスポートしました", "저장 데이터를 내보냈습니다", "存档已导出",
                "存檔已匯出")
        put("Saved to Download/%s. The Import button takes it back as is.",
                "Enregistré dans Download/%s. Le bouton Importer le reprend tel quel.",
                "Gespeichert in Download/%s. Die Importieren-Taste übernimmt die Datei unverändert.",
                "Salvato in Download/%s. Il pulsante Importa lo riprende così com'è.",
                "Salvo em Download/%s. O botão Importar o aceita como está.",
                "Download/%s に保存しました。インポートボタンでそのまま読み込めます。",
                "Download/%s 에 저장했습니다. 가져오기 버튼으로 그대로 불러올 수 있습니다.",
                "已保存到 Download/%s。可用“导入”按钮原样导入。",
                "已儲存到 Download/%s。可用「匯入」按鈕原樣匯入。")
        put("Export failed", "Échec de l'exportation", "Export fehlgeschlagen", "Esportazione non riuscita",
                "Falha na exportação", "エクスポートできませんでした", "내보내기 실패", "导出失败", "匯出失敗")
        // The controls editor
        put("Drag the controls where you want them.\nThe d-pad and A B X Y move together. Red: they touch.",
                "Faites glisser les commandes où vous voulez.\nLa croix et A B X Y bougent ensemble. En rouge : elles se touchent.",
                "Ziehe die Tasten an die gewünschte Stelle.\nSteuerkreuz und A B X Y bewegen sich gemeinsam. Rot: sie berühren sich.",
                "Trascina i comandi dove vuoi.\nLa croce direzionale e A B X Y si muovono insieme. In rosso: si toccano.",
                "Arraste os controles para onde quiser.\nO direcional e A B X Y se movem juntos. Em vermelho: estão se tocando.",
                "操作ボタンを好きな位置へドラッグしてください。\n十字ボタンと A B X Y は一緒に動きます。赤：重なっています。",
                "컨트롤을 원하는 곳으로 끌어 놓으세요.\n방향 버튼과 A B X Y는 함께 움직입니다. 빨간색: 서로 닿음.",
                "把按键拖到你想要的位置。\n十字键和 A B X Y 会一起移动。红色：互相重叠。",
                "把按鍵拖到你想要的位置。\n十字鍵和 A B X Y 會一起移動。紅色：互相重疊。")
        put("Reset", "Réinitialiser", "Zurücksetzen", "Ripristina", "Restaurar", "リセット", "초기화", "重置", "重設")
        put("Save", "Enregistrer", "Speichern", "Salva", "Salvar", "保存", "저장", "保存", "儲存")
        put("Controls saved", "Commandes enregistrées", "Steuerung gespeichert", "Comandi salvati", "Controles salvos",
                "保存しました", "저장했습니다", "已保存", "已儲存")
        put("Could not write config.txt", "Impossible d'écrire config.txt", "config.txt konnte nicht geschrieben werden",
                "Impossibile scrivere config.txt", "Não foi possível gravar config.txt", "config.txt を書き込めませんでした",
                "config.txt 를 쓸 수 없습니다", "无法写入 config.txt", "無法寫入 config.txt")
        // The game file, its preparation and the icon
        put("Game file (.nsp / .xci)", "Fichier du jeu (.nsp / .xci)", "Spieldatei (.nsp / .xci)", "File del gioco (.nsp / .xci)", "Arquivo do jogo (.nsp / .xci)", "ゲームファイル (.nsp / .xci)", "게임 파일 (.nsp / .xci)", "游戏文件 (.nsp / .xci)", "遊戲檔案 (.nsp / .xci)")
        put("Choose", "Choisir", "Auswählen", "Scegli", "Escolher", "選択", "선택", "选择", "選擇")
        put("Keys (prod.keys)", "Clés (prod.keys)", "Schlüssel (prod.keys)", "Chiavi (prod.keys)", "Chaves (prod.keys)", "キー (prod.keys)", "키 (prod.keys)", "密钥 (prod.keys)", "金鑰 (prod.keys)")
        put("Icon", "Icône", "Symbol", "Icona", "Ícone", "アイコン", "아이콘", "图标", "圖示")
        put("Choose a picture", "Choisir une image", "Bild auswählen", "Scegli un'immagine", "Escolher uma imagem", "画像を選択", "이미지 선택", "选择图片", "選擇圖片")
        put("Choose your game file (a Persona 5 Royal 1.0.0 .nsp or .xci) and your prod.keys.", "Choisissez le fichier de votre jeu (un .nsp ou .xci de Persona 5 Royal 1.0.0) et votre prod.keys.", "Wähle deine Spieldatei (eine .nsp oder .xci von Persona 5 Royal 1.0.0) und deine prod.keys.", "Scegli il file del tuo gioco (un .nsp o .xci di Persona 5 Royal 1.0.0) e il tuo prod.keys.", "Escolha o arquivo do seu jogo (um .nsp ou .xci de Persona 5 Royal 1.0.0) e o seu prod.keys.", "ゲームファイル（Persona 5 Royal 1.0.0 の .nsp または .xci）と prod.keys を選んでください。", "게임 파일(Persona 5 Royal 1.0.0 의 .nsp 또는 .xci)과 prod.keys 를 선택하세요.", "请选择你的游戏文件（Persona 5 Royal 1.0.0 的 .nsp 或 .xci）和 prod.keys。", "請選擇你的遊戲檔案（Persona 5 Royal 1.0.0 的 .nsp 或 .xci）和 prod.keys。")
        put("Choose the game", "Choisir le jeu", "Spiel auswählen", "Scegli il gioco", "Escolher o jogo", "ゲームを選択", "게임 선택", "选择游戏", "選擇遊戲")
        put("The game file can no longer be read (%s): choose it again.", "Le fichier du jeu ne peut plus être lu (%s) : choisissez-le à nouveau.", "Die Spieldatei kann nicht mehr gelesen werden (%s): wähle sie erneut aus.", "Il file del gioco non è più leggibile (%s): sceglilo di nuovo.", "O arquivo do jogo não pode mais ser lido (%s): escolha-o de novo.", "ゲームファイル (%s) を読み込めなくなりました。もう一度選んでください。", "게임 파일(%s)을 더 이상 읽을 수 없습니다. 다시 선택하세요.", "无法再读取游戏文件（%s）：请重新选择。", "無法再讀取遊戲檔案（%s）：請重新選擇。")
        put("Your prod.keys file is missing.", "Il manque votre fichier prod.keys.", "Deine prod.keys-Datei fehlt.", "Manca il tuo file prod.keys.", "Falta o seu arquivo prod.keys.", "prod.keys ファイルがありません。", "prod.keys 파일이 없습니다.", "缺少你的 prod.keys 文件。", "缺少你的 prod.keys 檔案。")
        put("Choose prod.keys", "Choisir prod.keys", "prod.keys auswählen", "Scegli prod.keys", "Escolher prod.keys", "prod.keys を選択", "prod.keys 선택", "选择 prod.keys", "選擇 prod.keys")
        put("Game: %s. It needs preparing: once, a few minutes.", "Jeu : %s. Il doit être préparé : une seule fois, quelques minutes.", "Spiel: %s. Es muss vorbereitet werden: einmalig, einige Minuten.", "Gioco: %s. Va preparato: una sola volta, qualche minuto.", "Jogo: %s. Precisa ser preparado: só uma vez, alguns minutos.", "ゲーム：%s。準備が必要です（最初の一度だけ、数分）。", "게임: %s. 준비가 필요합니다(한 번만, 몇 분).", "游戏：%s。需要准备：仅一次，几分钟。", "遊戲：%s。需要準備：僅一次，幾分鐘。")
        put("Prepare the game", "Préparer le jeu", "Spiel vorbereiten", "Prepara il gioco", "Preparar o jogo", "ゲームを準備", "게임 준비", "准备游戏", "準備遊戲")
        put("Game ready: %s", "Jeu prêt : %s", "Spiel bereit: %s", "Gioco pronto: %s", "Jogo pronto: %s", "ゲームの準備完了：%s", "게임 준비됨: %s", "游戏就绪：%s", "遊戲就緒：%s")
        put("Not a game file", "Ce n'est pas un fichier de jeu", "Keine Spieldatei", "Non è un file di gioco", "Não é um arquivo de jogo", "ゲームファイルではありません", "게임 파일이 아닙니다", "不是游戏文件", "不是遊戲檔案")
        put("Choose the base game's .nsp or .xci file (not the update's).", "Choisissez le fichier .nsp ou .xci du jeu de base (pas celui de la mise à jour).", "Wähle die .nsp- oder .xci-Datei des Grundspiels (nicht die des Updates).", "Scegli il file .nsp o .xci del gioco base (non quello dell'aggiornamento).", "Escolha o arquivo .nsp ou .xci do jogo base (não o da atualização).", "本体ゲームの .nsp または .xci を選んでください（アップデートのものではありません）。", "기본 게임의 .nsp 또는 .xci 파일을 선택하세요(업데이트 파일이 아님).", "请选择本体游戏的 .nsp 或 .xci 文件（不是更新文件）。", "請選擇本體遊戲的 .nsp 或 .xci 檔案（不是更新檔案）。")
        put("Not a keys file", "Ce n'est pas un fichier de clés", "Keine Schlüsseldatei", "Non è un file di chiavi", "Não é um arquivo de chaves", "キーファイルではありません", "키 파일이 아닙니다", "不是密钥文件", "不是金鑰檔案")
        put("That file has no keys (header_key). Choose your console's prod.keys.", "Ce fichier ne contient pas les clés (header_key). Choisissez le prod.keys de votre console.", "Diese Datei enthält keine Schlüssel (header_key). Wähle die prod.keys deiner Konsole.", "Quel file non contiene le chiavi (header_key). Scegli il prod.keys della tua console.", "Esse arquivo não tem as chaves (header_key). Escolha o prod.keys do seu console.", "このファイルにはキー（header_key）がありません。お使いの本体の prod.keys を選んでください。", "이 파일에는 키(header_key)가 없습니다. 본체의 prod.keys 를 선택하세요.", "该文件不含密钥（header_key）。请选择你主机的 prod.keys。", "該檔案不含金鑰（header_key）。請選擇你主機的 prod.keys。")
        put("The game could not be opened", "Impossible d'ouvrir le jeu", "Das Spiel konnte nicht geöffnet werden", "Impossibile aprire il gioco", "Não foi possível abrir o jogo", "ゲームを開けませんでした", "게임을 열 수 없습니다", "无法打开游戏", "無法開啟遊戲")
        put("Your home screen does not support shortcuts.", "Votre écran d'accueil ne prend pas en charge les raccourcis.", "Dein Startbildschirm unterstützt keine Verknüpfungen.", "La tua schermata Home non supporta le scorciatoie.", "Sua tela inicial não aceita atalhos.", "ホーム画面がショートカットに対応していません。", "홈 화면이 바로가기를 지원하지 않습니다.", "你的主屏幕不支持快捷方式。", "你的主畫面不支援捷徑。")
        put("Accept the prompt to put the shortcut with your picture on the home screen. The icon in the app drawer stays: Android does not let an app change its own.", "Acceptez la demande pour placer le raccourci avec votre image sur l'écran d'accueil. L'icône du tiroir d'applications ne change pas : Android ne laisse pas une app changer la sienne.", "Bestätige die Anfrage, um die Verknüpfung mit deinem Bild auf den Startbildschirm zu legen. Das Symbol in der App-Übersicht bleibt: Android lässt Apps ihr eigenes nicht ändern.", "Accetta la richiesta per mettere la scorciatoia con la tua immagine nella schermata Home. L'icona nel cassetto delle app resta: Android non lascia che un'app cambi la propria.", "Aceite o aviso para colocar o atalho com sua imagem na tela inicial. O ícone na gaveta de apps continua: o Android não deixa um app mudar o próprio.", "表示される確認を許可すると、画像付きのショートカットがホーム画面に追加されます。アプリ一覧のアイコンは変わりません（Android ではアプリが自分のアイコンを変更できません）。", "확인 창을 수락하면 이미지가 들어간 바로가기가 홈 화면에 추가됩니다. 앱 서랍의 아이콘은 그대로입니다(Android 는 앱이 자신의 아이콘을 바꾸지 못하게 합니다).", "接受提示即可将带有你图片的快捷方式放到主屏幕。应用抽屉中的图标不变：Android 不允许应用更改自己的图标。", "接受提示即可將帶有你圖片的捷徑放到主畫面。應用程式抽屜中的圖示不變：Android 不允許應用程式更改自己的圖示。")
        put("That picture could not be used.", "Impossible d'utiliser cette image.", "Dieses Bild kann nicht verwendet werden.", "Impossibile usare quell'immagine.", "Não foi possível usar essa imagem.", "その画像は使用できませんでした。", "그 이미지를 사용할 수 없습니다.", "无法使用该图片。", "無法使用該圖片。")
        put("Preparing the game", "Préparation du jeu", "Spiel wird vorbereitet", "Preparazione del gioco", "Preparando o jogo", "ゲームを準備中", "게임 준비 중", "正在准备游戏", "正在準備遊戲")
        put("This is needed only once. Keep the app open until it ends (a few minutes).", "Une seule fois suffit. Laissez l'app ouverte jusqu'à la fin (quelques minutes).", "Das ist nur einmal nötig. Lass die App geöffnet, bis es fertig ist (einige Minuten).", "Serve una sola volta. Tieni l'app aperta finché non termina (qualche minuto).", "Só é preciso uma vez. Deixe o app aberto até terminar (alguns minutos).", "最初の一度だけ必要です。終わるまでアプリを開いたままにしてください（数分）。", "한 번만 필요합니다. 끝날 때까지 앱을 열어 두세요(몇 분).", "只需一次。请保持应用打开直到完成（几分钟）。", "只需一次。請保持應用程式開啟直到完成（幾分鐘）。")
        put("Back", "Retour", "Zurück", "Indietro", "Voltar", "戻る", "뒤로", "返回", "返回")
        put("Opening the game…", "Ouverture du jeu…", "Spiel wird geöffnet…", "Apertura del gioco…", "Abrindo o jogo…", "ゲームを開いています…", "게임을 여는 중…", "正在打开游戏…", "正在開啟遊戲…")
        put("Done. You can play now.", "Terminé. Vous pouvez jouer.", "Fertig. Du kannst jetzt spielen.", "Fatto. Ora puoi giocare.", "Pronto. Já pode jogar.", "完了しました。プレイできます。", "완료되었습니다. 이제 플레이할 수 있습니다.", "完成。现在可以玩了。", "完成。現在可以玩了。")
        put("The game could not be prepared: ", "Le jeu n'a pas pu être préparé : ", "Das Spiel konnte nicht vorbereitet werden: ", "Impossibile preparare il gioco: ", "Não foi possível preparar o jogo: ", "ゲームを準備できませんでした：", "게임을 준비할 수 없습니다: ", "无法准备游戏：", "無法準備遊戲：")
        put("Extracting the game's shaders (%d of %d)…", "Extraction des shaders du jeu (%d sur %d)…", "Shader des Spiels werden extrahiert (%d von %d)…", "Estrazione degli shader del gioco (%d di %d)…", "Extraindo os shaders do jogo (%d de %d)…", "ゲームのシェーダーを抽出中（%d / %d）…", "게임 셰이더 추출 중(%d / %d)…", "正在提取游戏着色器（%d / %d）…", "正在擷取遊戲著色器（%d / %d）…")
        put("Translating the shaders (%d of %d)…", "Traduction des shaders (%d sur %d)…", "Shader werden übersetzt (%d von %d)…", "Traduzione degli shader (%d di %d)…", "Traduzindo os shaders (%d de %d)…", "シェーダーを変換中（%d / %d）…", "셰이더 변환 중(%d / %d)…", "正在转换着色器（%d / %d）…", "正在轉換著色器（%d / %d）…")
        put("Finishing…", "Finalisation…", "Wird abgeschlossen…", "Completamento…", "Finalizando…", "仕上げ中…", "마무리 중…", "正在完成…", "正在完成…")
        // Newer options, sections, driver/CPK/logs, and loading states
        put("Game setup", "Configuration du jeu", "Spieleinrichtung", "Configurazione del gioco", "Configuração do jogo",
                "ゲーム設定", "게임 설정", "游戏设置", "遊戲設定")
        put("Display and performance", "Affichage et performances", "Anzeige und Leistung", "Schermo e prestazioni",
                "Tela e desempenho", "表示とパフォーマンス", "화면 및 성능", "显示与性能", "顯示與效能")
        put("Controls", "Commandes", "Steuerung", "Comandi", "Controles", "操作", "컨트롤", "控制", "控制")
        put("Data and tools", "Données et outils", "Daten und Werkzeuge", "Dati e strumenti", "Dados e ferramentas",
                "データとツール", "데이터 및 도구", "数据与工具", "資料與工具")
        put("Hide controls", "Masquer les commandes", "Steuerung ausblenden", "Nascondi comandi", "Ocultar controles",
                "操作ボタンを隠す", "컨트롤 숨기기", "隐藏按键", "隱藏按鍵")
        put("No (visible)", "Non (visibles)", "Nein (sichtbar)", "No (visibili)", "Não (visíveis)",
                "いいえ（表示）", "아니요 (표시)", "否（显示）", "否（顯示）")
        put("Yes (invisible)", "Oui (invisibles)", "Ja (unsichtbar)", "Sì (invisibili)", "Sim (invisíveis)",
                "はい（非表示）", "예 (숨김)", "是（隐藏）", "是（隱藏）")
        put("Crowd NPCs", "Foule de PNJ", "NPC-Menschenmengen", "Folla di PNG", "Multidões de NPCs",
                "群衆NPC", "군중 NPC", "人群 NPC", "人群 NPC")
        put("Enabled (normal)", "Activé (normal)", "Aktiviert (normal)", "Attivato (normale)", "Ativado (normal)",
                "有効（標準）", "켜짐 (기본)", "开启（默认）", "開啟（預設）")
        put("Disabled (more FPS)", "Désactivé (plus de FPS)", "Deaktiviert (mehr FPS)", "Disattivato (più FPS)",
                "Desativado (mais FPS)", "無効（FPS向上）", "꺼짐 (FPS 향상)", "关闭（更高帧率）", "關閉（更高影格率）")
        put("Post-processing (bloom)", "Post-traitement (bloom)", "Nachbearbeitung (Bloom)", "Post-elaborazione (bloom)",
                "Pós-processamento (bloom)", "ポストプロセス（ブルーム）", "후처리 (블룸)", "后处理（泛光）", "後製處理（泛光）")
        put("Physical gamepad buttons", "Boutons de manette", "Controller-Tasten", "Pulsanti del controller",
                "Botões do controle físico", "コントローラー配列", "게임패드 버튼 배열", "手柄按键布局", "手把按鍵配置")
        put("Nintendo (A right, B down)", "Nintendo (A droite, B bas)", "Nintendo (A rechts, B unten)",
                "Nintendo (A destra, B giù)", "Nintendo (A direita, B baixo)", "Nintendo（A右、B下）",
                "Nintendo (A 오른쪽, B 아래)", "Nintendo（A右，B下）", "Nintendo（A右，B下）")
        put("Xbox / PC (A down, B right)", "Xbox / PC (A bas, B droite)", "Xbox / PC (A unten, B rechts)",
                "Xbox / PC (A giù, B destra)", "Xbox / PC (A baixo, B direita)", "Xbox / PC（A下、B右）",
                "Xbox / PC (A 아래, B 오른쪽)", "Xbox / PC（A下，B右）", "Xbox / PC（A下，B右）")
        put("Touch stick sensitivity", "Sensibilité du stick tactile", "Empfindlichkeit des Touch-Sticks",
                "Sensibilità stick touch", "Sensibilidade do analógico", "タッチスティック感度", "터치 스틱 감도",
                "触屏摇杆灵敏度", "觸控搖桿靈敏度")
        put("Touch camera sensitivity", "Sensibilité de la caméra tactile", "Empfindlichkeit der Touch-Kamera",
                "Sensibilità camera touch", "Sensibilidade da câmera", "タッチカメラ感度", "터치 카메라 감도",
                "触屏视角灵敏度", "觸控視角靈敏度")
        put("Translation / CPK mod", "Traduction / Mod CPK", "Übersetzung / CPK-Mod", "Traduzione / Mod CPK",
                "Tradução / Mod CPK", "翻訳 / CPK MOD", "번역 / CPK 모드", "汉化 / CPK 模组", "翻譯 / CPK 模組")
        put("Import CPK", "Importer CPK", "CPK importieren", "Importa CPK", "Importar CPK", "CPKをインポート",
                "CPK 가져오기", "导入 CPK", "匯入 CPK")
        put("GPU driver: system", "Pilote GPU : système", "GPU-Treiber: System", "Driver GPU: sistema",
                "Driver de GPU: sistema", "GPUドライバ：システム", "GPU 드라이버: 시스템", "GPU 驱动：系统默认",
                "GPU 驅動：系統預設")
        put("GPU driver: %s", "Pilote GPU : %s", "GPU-Treiber: %s", "Driver GPU: %s", "Driver de GPU: %s",
                "GPUドライバ：%s", "GPU 드라이버: %s", "GPU 驱动：%s", "GPU 驅動：%s")
        put("Remove", "Retirer", "Entfernen", "Rimuovi", "Remover", "削除", "제거", "移除", "移除")
        put("System driver restored", "Pilote système rétabli", "Systemtreiber wiederhergestellt",
                "Driver di sistema ripristinato", "Driver do sistema restaurado", "システムドライバに戻しました",
                "시스템 드라이버로 복원됨", "已恢复系统驱动", "已恢復系統驅動")
        put("No .so file inside", "Aucun fichier .so à l'intérieur", "Keine .so-Datei enthalten",
                "Nessun file .so all'interno", "Nenhum arquivo .so encontrado", ".so ファイルが含まれていません",
                "내부에 .so 파일이 없습니다", "内部未找到 .so 文件", "內部找不到 .so 檔案")
        put("Driver imported", "Pilote importé", "Treiber importiert", "Driver importato", "Driver importado",
                "ドライバをインポートしました", "드라이버 가져오기 완료", "驱动已导入", "驅動已匯入")
        put("%s\n\nClose the game completely and start it again. To go back to the system driver press Remove.",
                "%s\n\nFermez complètement le jeu puis relancez-le. Pour revenir au pilote système, appuyez sur Retirer.",
                "%s\n\nSchließe das Spiel vollständig und starte es neu. Tippe auf Entfernen, um zum Systemtreiber zurückzukehren.",
                "%s\n\nChiudi completamente il gioco e riavvialo. Per tornare al driver di sistema premi Rimuovi.",
                "%s\n\nFeche o jogo completamente e abra-o de novo. Para voltar ao driver do sistema, toque em Remover.",
                "%s\n\nゲームを完全に閉じてから再起動してください。システムドライバに戻すには「削除」を押してください。",
                "%s\n\n게임을 완전히 닫은 뒤 다시 실행하세요. 시스템 드라이버로 돌아가려면 제거를 누르세요.",
                "%s\n\n请完全关闭游戏后重新启动。要恢复系统驱动请点击移除。",
                "%s\n\n請完全關閉遊戲後重新啟動。要恢復系統驅動請點擊移除。")
        put("Driver import failed", "Échec de l'importation du pilote", "Treiberimport fehlgeschlagen",
                "Importazione driver non riuscita", "Falha ao importar o driver", "ドライバのインポートに失敗しました",
                "드라이버 가져오기 실패", "驱动导入失败", "驅動匯入失敗")
        put("Translation installed to mods/translation/ (as PATCH1.CPK)",
                "Traduction installée dans mods/translation/ (PATCH1.CPK)",
                "Übersetzung in mods/translation/ installiert (PATCH1.CPK)",
                "Traduzione installata in mods/translation/ (PATCH1.CPK)",
                "Tradução instalada em mods/translation/ (PATCH1.CPK)",
                "翻訳を mods/translation/ (PATCH1.CPK) にインストールしました",
                "번역이 mods/translation/ (PATCH1.CPK)에 설치되었습니다",
                "翻译已安装至 mods/translation/（PATCH1.CPK）",
                "翻譯已安裝至 mods/translation/（PATCH1.CPK）")
        put("Error importing CPK: %s", "Erreur lors de l'importation du CPK : %s", "Fehler beim CPK-Import: %s",
                "Errore nell'importazione del CPK: %s", "Erro ao importar CPK: %s", "CPKのインポートエラー：%s",
                "CPK 가져오기 오류: %s", "导入 CPK 出错：%s", "匯入 CPK 發生錯誤：%s")
        put("Debug logs", "Journaux de débogage", "Debug-Protokolle", "Log di debug", "Registros de depuração",
                "デバッグログ", "디버그 로그", "调试日志", "除錯日誌")
        put("Export logs", "Exporter les journaux", "Protokolle exportieren", "Esporta log", "Exportar registros",
                "ログをエクスポート", "로그 내보내기", "导出日志", "匯出日誌")
        put("Logs exported to Download/p5r-log.txt", "Journaux exportés dans Download/p5r-log.txt",
                "Protokolle nach Download/p5r-log.txt exportiert", "Log esportati in Download/p5r-log.txt",
                "Registros exportados para Download/p5r-log.txt", "ログを Download/p5r-log.txt に書き出しました",
                "로그를 Download/p5r-log.txt에 내보냈습니다", "日志已导出至 Download/p5r-log.txt",
                "日誌已匯出至 Download/p5r-log.txt")
        put("Share log file", "Partager le fichier journal", "Protokolldatei teilen", "Condividi file di log",
                "Compartilhar arquivo de registro", "ログファイルを共有", "로그 파일 공유", "分享日志文件", "分享日誌檔案")
        put("Error exporting logs: %s", "Erreur lors de l'exportation des journaux : %s",
                "Fehler beim Exportieren der Protokolle: %s", "Errore nell'esportazione dei log: %s",
                "Erro ao exportar registros: %s", "ログのエクスポートエラー：%s", "로그 내보내기 오류: %s",
                "导出日志出错：%s", "匯出日誌發生錯誤：%s")
        put("Working...", "Traitement en cours...", "Wird ausgeführt...", "Operazione in corso...", "Processando...",
                "処理中…", "처리 중...", "处理中…", "處理中…")
        put("Importing driver...", "Importation du pilote...", "Treiber wird importiert...",
                "Importazione del driver...", "Importando driver...", "ドライバをインポート中…", "드라이버 가져오는 중...",
                "正在导入驱动…", "正在匯入驅動…")
        put("Importing CPK...", "Importation du CPK...", "CPK wird importiert...", "Importazione del CPK...",
                "Importando CPK...", "CPKをインポート中…", "CPK 가져오는 중...", "正在导入 CPK…", "正在匯入 CPK…")
        put("Exporting saves...", "Exportation des sauvegardes...", "Spielstände werden exportiert...",
                "Esportazione dei salvataggi...", "Exportando jogos salvos...", "セーブデータをエクスポート中…",
                "저장 데이터 내보내는 중...", "正在导出存档…", "正在匯出存檔…")
        put("Importing saves...", "Importation des sauvegardes...", "Spielstände werden importiert...",
                "Importazione dei salvataggi...", "Importando jogos salvos...", "セーブデータをインポート中…",
                "저장 데이터 가져오는 중...", "正在导入存档…", "正在匯入存檔…")
        put("Exporting logs...", "Exportation des journaux...", "Protokolle werden exportiert...",
                "Esportazione dei log...", "Exportando registros...", "ログをエクスポート中…", "로그 내보내는 중...",
                "正在导出日志…", "正在匯出日誌…")
        put("Drag controls to move them. D-pad and A B X Y move together.\nDashed red rings with ! overlap. Tab selects and arrows nudge.",
                "Faites glisser les commandes. La croix et A B X Y bougent ensemble.\nLes cercles rouges en pointillés avec ! se chevauchent. Tab sélectionne, les flèches déplacent.",
                "Ziehe die Tasten. Steuerkreuz und A B X Y bewegen sich gemeinsam.\nGestrichelte rote Kreise mit ! überlappen sich. Tab wählt aus, Pfeiltasten verschieben.",
                "Trascina i comandi. La croce direzionale e A B X Y si muovono insieme.\nI cerchi rossi tratteggiati con ! si sovrappongono. Tab seleziona, le frecce spostano.",
                "Arraste os controles. O direcional e A B X Y se movem juntos.\nCírculos vermelhos tracejados com ! se sobrepõem. Tab seleciona e as setas movem.",
                "ボタンをドラッグして移動します。十字キーと A B X Y は一緒に動きます。\n! 付きの赤い破線円は重なっています。Tab で選択し、矢印キーで微調整できます。",
                "컨트롤을 끌어 이동하세요. 방향 버튼과 A B X Y는 함께 움직입니다.\n! 표시가 있는 빨간 점선 원은 서로 겹칩니다. Tab으로 선택하고 방향키로 이동할 수 있습니다.",
                "拖动按键调整位置。十字键和 A B X Y 会一起移动。\n带 ! 的红色虚线圈表示重叠。按 Tab 选择，方向键微调。",
                "拖曳按鍵調整位置。十字鍵和 A B X Y 會一起移動。\n帶 ! 的紅色虛線圈表示重疊。按 Tab 選擇，方向鍵微調。")
        put("Overlapping controls: %d", "Commandes superposées : %d", "Überlappende Tasten: %d",
                "Comandi sovrapposti: %d", "Controles sobrepostos: %d", "重なっているボタン：%d",
                "겹치는 컨트롤: %d", "重叠的按键：%d", "重疊的按鍵：%d")
        put("Ready", "Prêt", "Bereit", "Pronto", "Pronto", "準備完了", "준비됨", "就绪", "就緒")
        put("Setup needed", "Configuration requise", "Einrichtung nötig", "Configurazione richiesta",
                "Configuração necessária", "セットアップが必要", "설정 필요", "需要设置", "需要設定")
        put("Installed", "Installé", "Installiert", "Installato", "Instalado", "インストール済み", "설치됨", "已安装", "已安裝")
        put("Missing", "Manquant", "Fehlt", "Mancante", "Ausente", "未設定", "없음", "缺失", "缺少")
        put("Not selected", "Non sélectionné", "Nicht ausgewählt", "Non selezionato", "Não selecionado", "未選択",
                "선택되지 않음", "未选择", "未選擇")
        put("Display", "Affichage", "Anzeige", "Schermo", "Tela", "表示", "화면", "显示", "顯示")
        put("Preparing", "Préparation", "Vorbereitung", "Preparazione", "Preparando", "準備中", "준비 중", "准备中", "準備中")
        put("Done", "Terminé", "Fertig", "Fatto", "Concluído", "完了", "완료", "完成", "完成")
        put("Error", "Erreur", "Fehler", "Errore", "Erro", "エラー", "오류", "错误", "錯誤")
        put("Appearance and output", "Apparence et affichage", "Darstellung und Ausgabe", "Aspetto e schermo",
                "Aparência e tela", "外観と出力", "화면 및 출력", "外观与输出", "外觀與輸出")
        put("Game files", "Fichiers du jeu", "Spieldateien", "File di gioco", "Arquivos do jogo",
                "ゲームファイル", "게임 파일", "游戏文件", "遊戲檔案")
        put("Shortcut", "Raccourci", "Verknüpfung", "Scorciatoia", "Atalho",
                "ショートカット", "바로가기", "快捷方式", "捷徑")
        put("Saves and mods", "Sauvegardes et mods", "Spielstände und Mods", "Salvataggi e mod",
                "Jogos salvos e mods", "セーブとMOD", "저장 및 모드", "存档与模组", "存檔與模組")
        put("System and tools", "Système et outils", "System und Werkzeuge", "Sistema e strumenti",
                "Sistema e ferramentas", "システムとツール", "시스템 및 도구", "系统与工具", "系統與工具")
        put("Graphics and performance", "Graphismes et performances", "Grafik und Leistung", "Grafica e prestazioni",
                "Gráficos e desempenho", "グラフィックと性能", "그래픽 및 성능", "画质与性能", "畫質與效能")
        put("Touch layout", "Disposition tactile", "Touch-Layout", "Layout touch", "Layout tátil", "タッチ配置",
                "터치 레이아웃", "触屏布局", "觸控配置")
        put("Sensitivity and gamepad", "Sensibilité et manette", "Empfindlichkeit und Controller",
                "Sensibilità e controller", "Sensibilidade e controle", "感度とコントローラー", "감도 및 게임패드",
                "灵敏度与手柄", "靈敏度與手把")
        put("Custom", "Personnalisé", "Benutzerdefiniert", "Personalizzato", "Personalizado", "カスタム", "사용자 지정",
                "自定义", "自訂")
        put("GPU driver", "Pilote GPU", "GPU-Treiber", "Driver GPU", "Driver de GPU", "GPUドライバ", "GPU 드라이버",
                "GPU 驱动", "GPU 驅動")
        put("System", "Système", "System", "Sistema", "Sistema", "システム", "시스템", "系统默认", "系統預設")
        put("Setup", "Config.", "Setup", "Config.", "Config.", "設定", "설정", "设置", "設定")
        put("Data", "Données", "Daten", "Dati", "Dados", "データ", "데이터", "数据", "資料")
        // Audit UI/UX additions: theme, permissions, states, CTAs, free controls editor
        put("OK", "OK", "OK", "OK", "OK", "OK", "확인", "确定", "確定")
        put("Retry", "Réessayer", "Erneut versuchen", "Riprova", "Tentar novamente", "再試行", "다시 시도", "重试", "重試")
        put("Cannot open selected game file", "Impossible d'ouvrir le fichier de jeu sélectionné",
                "Ausgewählte Spieldatei kann nicht geöffnet werden", "Impossibile aprire il file di gioco selezionato",
                "Não foi possível abrir o arquivo do jogo selecionado", "選択したゲームファイルを開けません",
                "선택한 게임 파일을 열 수 없습니다", "无法打开所选游戏文件", "無法開啟所選遊戲檔案")
        put("Unknown error", "Erreur inconnue", "Unbekannter Fehler", "Errore sconosciuto", "Erro desconhecido",
                "不明なエラー", "알 수 없는 오류", "未知错误", "未知錯誤")
        put("App theme", "Thème de l'application", "App-Design", "Tema dell'app", "Tema do app",
                "アプリテーマ", "앱 테마", "应用主题", "應用程式主題")
        put("Dark", "Sombre", "Dunkel", "Scuro", "Escuro", "ダーク", "다크", "深色", "深色")
        put("Light", "Clair", "Hell", "Chiaro", "Claro", "ライト", "라이트", "浅色", "淺色")
        put("System default", "Système", "Systemstandard", "Predefinito di sistema", "Padrão do sistema",
                "システム設定", "시스템 기본값", "跟随系统", "跟隨系統")
        put("Choose game", "Choisir le jeu", "Spiel wählen", "Scegli gioco", "Escolher jogo",
                "ゲームを選択", "게임 선택", "选择游戏", "選擇遊戲")
        put("Choose keys", "Choisir les clés", "Schlüssel wählen", "Scegli chiavi", "Escolher chaves",
                "キーを選択", "키 선택", "选择密钥", "選擇金鑰")
        put("Create a home-screen shortcut with your own image",
                "Créer un raccourci d'écran d'accueil avec votre propre image",
                "Startbildschirm-Verknüpfung mit eigenem Bild erstellen",
                "Crea una scorciatoia sulla schermata Home con la tua immagine",
                "Crie um atalho na tela inicial com a sua imagem",
                "お好みの画像でホーム画面ショートカットを作成します",
                "원하는 이미지로 홈 화면 바로가기를 만듭니다",
                "使用自定义图片创建主屏幕快捷方式",
                "使用自訂圖片建立主畫面捷徑")
        put("Grant all-files access first so settings can be saved.",
                "Autorisez d'abord l'accès à tous les fichiers pour enregistrer les réglages.",
                "Erlaube zuerst den Zugriff auf alle Dateien, damit Einstellungen gespeichert werden.",
                "Concedi prima l'accesso a tutti i file per salvare le impostazioni.",
                "Permita o acesso a todos os arquivos primeiro para salvar as configurações.",
                "設定を保存するには、先にすべてのファイルへのアクセスを許可してください。",
                "설정을 저장하려면 먼저 모든 파일 액세스 권한을 허용하세요.",
                "请先授予所有文件访问权限以保存设置。",
                "請先授予所有檔案存取權以儲存設定。")
        put("Show and respond to touch controls in game",
                "Afficher et activer les commandes tactiles en jeu",
                "Touch-Steuerung im Spiel anzeigen und verwenden",
                "Mostra e attiva i comandi touch in gioco",
                "Exibir e ativar os controles táteis no jogo",
                "ゲーム内でタッチ操作を表示して有効にします",
                "게임에서 터치 컨트롤을 표시하고 사용합니다",
                "在游戏中显示并响应触屏按键",
                "在遊戲中顯示並回應觸控按鍵")
        put("Keep touch areas active while buttons stay invisible",
                "Garder les zones tactiles actives tout en masquant les boutons",
                "Touch-Bereiche aktiv lassen, während Tasten unsichtbar bleiben",
                "Mantieni attive le aree touch con i pulsanti invisibili",
                "Manter as áreas táteis ativas com os botões invisíveis",
                "ボタンを非表示にしたままタッチ入力のみ有効にします",
                "버튼을 숨긴 채 터치 입력 영역만 유지합니다",
                "隐藏按键图标，但保留触屏点击区域",
                "隱藏按鍵圖示，但保留觸控點擊區域")
        put("No saves yet", "Aucune sauvegarde", "Noch keine Spielstände", "Nessun salvataggio",
                "Ainda sem jogos salvos", "セーブデータなし", "저장 데이터 없음", "暂无存档", "尚無存檔")
        put("%d save slots", "%d emplacements", "%d Spielstände", "%d slot di salvataggio",
                "%d espaços salvos", "セーブスロット %d 件", "저장 슬롯 %d개", "%d 个存档位", "%d 個存檔位")
        put("Installed (PATCH1.CPK)", "Installé (PATCH1.CPK)", "Installiert (PATCH1.CPK)",
                "Installato (PATCH1.CPK)", "Instalado (PATCH1.CPK)", "インストール済み (PATCH1.CPK)",
                "설치됨 (PATCH1.CPK)", "已安装 (PATCH1.CPK)", "已安裝 (PATCH1.CPK)")
        put("Not installed", "Non installé", "Nicht installiert", "Non installato", "Não instalado",
                "未インストール", "설치되지 않음", "未安装", "未安裝")
        put("CPK mod removed", "Mod CPK retiré", "CPK-Mod entfernt", "Mod CPK rimossa",
                "Mod CPK removido", "CPK MODを削除しました", "CPK 모드가 제거되었습니다",
                "已移除 CPK 模组", "已移除 CPK 模組")
        put("Processing keys…", "Vérification des clés…", "Schlüssel werden geprüft…",
                "Verifica delle chiavi…", "Verificando chaves…", "キーを確認中…",
                "키 확인 중…", "正在验证密钥…", "正在驗證金鑰…")
        put("Preparing icon…", "Préparation de l'icône…", "Symbol wird vorbereitet…",
                "Preparazione dell'icona…", "Preparando ícone…", "アイコンを準備中…",
                "아이콘 준비 중…", "正在准备图标…", "正在準備圖示…")
        put("Build still incompatible", "Version toujours incompatible", "Version weiterhin inkompatibel",
                "Versione ancora incompatibile", "Versão ainda incompatível", "ビルドがまだ一致しません",
                "빌드가 여전히 호환되지 않습니다", "版本仍不兼容", "版本仍不相容")
        put("Stick", "Stick", "Stick", "Stick", "Stick", "スティック", "스틱", "摇杆", "搖桿")
        put("Free move", "Déplacement libre", "Frei bewegen", "Spostamento libero", "Movimento livre",
                "自由移動", "자유 이동", "自由移动", "自由移動")
        put("Link D-pad / ABXY", "Lier croix / ABXY", "Steuerkreuz / ABXY koppeln", "Collega croce / ABXY",
                "Agrupar D-pad / ABXY", "十字・ABXY連動", "십자키/ABXY 묶기", "联动十字键/ABXY", "連動十字鍵/ABXY")
        put("Size", "Taille", "Größe", "Dimensione", "Tamanho", "サイズ", "크기", "大小", "大小")
        put("Reset button", "Réinit. bouton", "Taste zurücksetzen", "Ripristina tasto", "Redefinir botão",
                "このボタンを戻す", "버튼 초기화", "重置此按键", "重設此按鍵")
        put("Hide bar", "Masquer", "Ausblenden", "Nascondi", "Ocultar", "隠す", "숨기기", "隐藏工具栏", "隱藏工具列")
        put("Show toolbar", "Afficher la barre", "Leiste anzeigen", "Mostra barra", "Mostrar barra",
                "ツールバーを表示", "도구 모음 표시", "显示工具栏", "顯示工具列")
        put("Selected: %s", "Sélectionné : %s", "Ausgewählt: %s", "Selezionato: %s", "Selecionado: %s",
                "選択中：%s", "선택됨: %s", "已选择：%s", "已選擇：%s")
        put("Tap and drag any control freely. Drag slider to resize selected control.",
                "Touchez et déplacez librement chaque commande. Utilisez le curseur pour redimensionner.",
                "Tippe und ziehe jede Taste frei. Nutze den Regler für die Größe der ausgewählten Taste.",
                "Tocca e trascina liberamente ogni comando. Usa il cursore per ridimensionarlo.",
                "Toque e arraste cada controle livremente. Use o controle deslizante para redimensionar.",
                "各ボタンを自由にドラッグ移動できます。スライダーで選択中のボタンの大きさを調整します。",
                "모든 컨트롤을 자유롭게 드래그하세요. 슬라이더로 선택한 버튼 크기를 조절합니다.",
                "可自由拖动任意按键。拖动滑块可调整所选按键大小。",
                "可自由拖曳任意按鍵。拖曳滑桿可調整所選按鍵大小。")
        put("Touch controls layout canvas", "Zone de disposition des commandes tactiles",
                "Leinwand für Touch-Steuerung", "Area layout comandi touch", "Tela de layout de controles táteis",
                "タッチ操作レイアウト編集エリア", "터치 컨트롤 배치 캔버스", "触屏按键布局画布", "觸控按鍵配置畫布")
        put("Keys installed", "Clés installées", "Schlüssel installiert", "Chiavi installate", "Chaves instaladas",
                "キーをインストールしました", "키가 설치되었습니다", "密钥已安装", "金鑰已安裝")
        put("Undo", "Annuler", "Rückgängig", "Annulla", "Desfazer", "元に戻す", "실행 취소", "撤销", "復原")
        put("Move bar", "Déplacer barre", "Leiste bewegen", "Sposta barra", "Mover barra",
                "バー移動", "바 이동", "移动工具栏", "移動工具列")
        put("Discard unsaved changes?", "Ignorer les modifications non enregistrées ?",
                "Ungespeicherte Änderungen verwerfen?", "Scartare le modifiche non salvate?",
                "Descartar alterações não salvas?", "未保存の変更を破棄しますか？",
                "저장하지 않은 변경 사항을 버릴까요?", "放弃未保存的更改？", "放棄未儲存的變更？")
        put("Your control layout changes have not been saved yet.",
                "Vos modifications de disposition n'ont pas encore été enregistrées.",
                "Deine Änderungen am Steuerungs-Layout wurden noch nicht gespeichert.",
                "Le modifiche al layout dei comandi non sono ancora state salvate.",
                "As alterações no layout dos controles ainda não foram salvas.",
                "操作ボタンの配置変更はまだ保存されていません。",
                "컨트롤 배치 변경 사항이 아직 저장되지 않았습니다.",
                "你的按键布局更改尚未保存。",
                "你的按鍵配置變更尚未儲存。")
        put("Keep editing", "Continuer", "Weiter bearbeiten", "Continua", "Continuar",
                "編集を続ける", "계속 편집", "继续编辑", "繼續編輯")
        put("Discard", "Ignorer", "Verwerfen", "Scarta", "Descartar", "破棄", "버리기", "放弃", "放棄")
        put("Resize %s", "Redimensionner %s", "%s skalieren", "Ridimensiona %s", "Redimensionar %s",
                "%s のサイズ変更", "%s 크기 조절", "调整 %s 大小", "調整 %s 大小")
        put("Saving…", "Enregistrement…", "Wird gespeichert…", "Salvataggio…", "Salvando…",
                "保存中…", "저장 중…", "正在保存…", "正在儲存…")
    }
}
