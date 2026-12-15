package com.elite.sch.app.ui.share

/**
 * ARQUIVO NOVO (aditivo). NÃO COMPILADO pelo designer: rode o build e corrija o que o compilador apontar.
 * Modelos e configuração do Estúdio de compartilhamento. Não depende de Android; pode ser testado na JVM.
 */

/** Chave única para ligar/desligar o novo menu. Em caso de problema, volte para false e o app usa o menu antigo. */
object ShareConfig {
    const val USE_SHARE_STUDIO = true

    /** Liga o botão "Gerar vídeo do treino" no Estúdio. Em caso de problema, false esconde o botão e nada mais muda. */
    const val USE_SHARE_VIDEO = true

    /** Link do site; é o que o botão "Link" copia e o que vai no texto do WhatsApp. */
    const val SHARE_URL = "https://elitesch.web.app"

    /**
     * ID do app no Facebook for Developers (grátis). Necessário para o adesivo direto nos Stories.
     * Enquanto estiver vazio, o botão Stories cai no menu padrão do Android (continua funcionando).
     */
    const val INSTAGRAM_APP_ID = ""

    /** Metros escondidos em cada ponta quando "Ocultar início e fim da rota" está ligado. */
    const val TRIM_METERS = 200.0

    /** Os modelos novos são desenhados em 360 unidades de largura; bitmap final = 1080 px (fator 3). */
    const val LAYOUT_UNITS_WIDTH = 360f
    const val EXPORT_WIDTH_PX = 1080
    const val EXPORT_WIDTH_PADRAO_PX = 1200 // largura do cartão padrão existente

    /** Máximo de parciais desenhadas no modelo Parciais. */
    const val MAX_SPLITS = 30
}

enum class ShareLayout(
    val title: String,
    val hint: String,
    val transparent: Boolean,
    /** Altura em unidades (largura sempre 360). PADRAO usa 1200x1500 do gerador existente. Alguns modelos calculam a altura real em ShareRenderer.heightUnits. */
    val heightUnits: Float,
    /** true = mostra "Elevação" quando o ganho de altitude estiver disponível (altitude do GPS, ver ShareElevation). */
    val usesElevation: Boolean = false
) {
    PADRAO("Cartão Elite", "O padrão do app. Bom para enviar em conversas.", false, 450f),
    ROTA("Rota", "Cole sobre uma foto do percurso nos Stories.", true, 360f),
    DISTANCIA("Distância", "Número grande: lê bem em qualquer foto.", true, 240f),
    FAIXA("Faixa", "Barra para o rodapé da foto ou do vídeo.", true, 128f),
    PARCIAIS("Parciais", "Mostra a corrida km a km. Corredores curtem.", true, 300f),
    MISSAO("Missão cumprida", "O carimbo do Elite para fechar o treino.", true, 320f),

    // ---- modelos inspirados nos cards de referência (todos transparentes, com o logo Elite)
    LATERAL("Lateral", "Números na vertical, na borda da foto.", true, 640f, true),
    LATERAL_LIMPO("Lateral limpo", "Só os números na borda, sem a rota.", true, 640f, true),
    LISTA_ROTA("Lista com rota", "Rota grande e lista de dados embaixo.", true, 380f, true),
    LISTA("Lista", "Lista de dados com pontilhado. Discreta.", true, 146f, true),
    CENTRO_ROTA("Centro com rota", "Dados centralizados sobre a rota.", true, 320f, true),
    CENTRO("Centro", "Dados centralizados, sem rota.", true, 320f, true),
    PILULAS("Pílulas", "Etiquetas arredondadas. Boas para o canto da foto.", true, 120f, true),
    PARCIAIS_LISTA("Parciais por km", "Uma barra por km, em lista.", true, 160f),
    PILHA("Pilha", "Números grandes empilhados e rota pequena.", true, 410f, true)
}

/** Cores de tinta dos modelos transparentes. ARGB. */
enum class ShareInk(
    val label: String,
    val ink: Int,
    val inkSub: Int,
    val accent: Int,
    val halo: Int,
    val textShadow: Boolean
) {
    OSSO("Tinta clara", 0xFFECE8DA.toInt(), 0xB8ECE8DA.toInt(), 0xFFA3B565.toInt(), 0x59000000, true),
    GRAFITE("Tinta escura", 0xFF14170F.toInt(), 0xB314170F.toInt(), 0xFF5D6B34.toInt(), 0x59FFFFFF, false),
    OLIVA("Tinta verde", 0xFFA3B565.toInt(), 0xC7A3B565.toInt(), 0xFFECE8DA.toInt(), 0x59000000, true)
}

/** Fundo da PRÉVIA (não entra na imagem exportada). */
enum class ShareBackdrop(val label: String) {
    XADREZ("Fundo transparente"),
    ESCURO("Fundo escuro"),
    CLARO("Fundo claro")
}

enum class ShareAction { STORIES, WHATSAPP, LINK, COPY, SAVE, MORE }
