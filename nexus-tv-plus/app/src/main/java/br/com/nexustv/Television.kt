package br.com.nexustv

import android.view.KeyEvent as K
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay


@Composable
fun Television(model: LibraryModel, activity: MainActivity) {
    val state by model.state.collectAsStateWithLifecycle()
    val lib=state.library
    val prefs=remember { activity.getSharedPreferences("live",0) }
    var auto by remember { mutableStateOf(prefs.getBoolean("sync",true)) }
    var extraRefresh by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    var sync by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var allowWeb by remember { mutableStateOf(!auto) }
    var selected by remember { mutableStateOf<String?>(null) }
    var lastTitle by remember { mutableStateOf(prefs.getString("last",null)) }
    var guide by remember { mutableStateOf(true) }
    var pane by remember { mutableIntStateOf(0) }
    var topFocus by remember { mutableIntStateOf(0) }
    var inTabs by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf<String?>(null) }
    var previewKey by remember { mutableStateOf<String?>(null) }
    var interacted by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf("Início") }
    val catalog=page!="Ao vivo"
    var menuFocus by remember { mutableIntStateOf(-1) }
    var settings by remember { mutableStateOf(false) }
    var demoMode by remember { mutableStateOf(false) }
    var pointer by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var counter by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf(false) }
    var digits by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var find by remember { mutableStateOf(false) }
    val failed=remember { mutableStateListOf<String>() }
    var webStars by remember { mutableStateOf(prefs.getStringSet("stars",emptySet())?.toSet().orEmpty()) }
    val listState=rememberLazyListState()
    val channels=remember(lib.stations) { lineup(lib) }
    val channel=channels.firstOrNull { it.key==selected }
    val currentIndex=channels.indexOf(channel)
    val starred=lib.favorites+webStars
    var names by remember { mutableStateOf(prefs.getStringSet("brazuca",emptySet()).orEmpty().toSet()) }
    var vikings by remember { mutableStateOf("Consultando Vikings…") }
    var extra by remember { mutableStateOf(emptyList<Station>()) }
    var fetching by remember { mutableStateOf(false) }
    LaunchedEffect(pane,refresh){
        if(pane==5){
            fetching=true
            try {
                do {
                    val report=Vikings.inspect()
                    vikings=report.status
                    val fresh=Brazuca.index()+report.items.map { it.title }
                    if(report.items.isNotEmpty() && report.items!=extra){
                        extra=report.items
                        extraRefresh++
                    }
                    if(fresh.isNotEmpty()){
                        names=fresh
                        prefs.edit().putStringSet("brazuca",fresh).apply()
                    }
                    fetching=false
                    delay(REFRESH_MS)
                } while(auto)
            } finally { fetching=false }
        }
    }
    val visible=remember(channels,pane,starred,query,names) {
        channels.filter { (pane!=5 || (it.station?.tuned==true && Brazuca.matches(it.title,names))) && inSection(it,pane,starred) && (it.title.contains(query,true)||it.subtitle.contains(query,true)) }
    }
    val index=visible.indexOfFirst { it.key==focused }.takeIf { it>=0 }
        ?: visible.indexOf(channel).coerceAtLeast(0)
    val cursor=if(inTabs) -1 else index
    fun reveal(){info=true;counter++}
    fun watch(item:Service, full:Boolean, user:Boolean=true) {
        if(user){interacted=true;failed.clear()}
        previewKey=null
        if(item.key!=selected) status="" else if(status=="Sinal indisponível"||status=="Encerrado")retry++
        selected=item.key
        if(item.station?.tuned==true){
            lastTitle=item.title
            prefs.edit().putString("last",item.title).apply()
        }
        if(user || !inTabs) focused=item.key
        pointer=false
        playing=true
        digits=""
        if(item.web?.embedded==false && full){
            guide=true;info=false
            if(user)openProvider(activity,item.web)
            return
        }
        guide=!full
        if(full) reveal() else info=false
    }
    fun tune(item:Service)=watch(item,true)
    fun showGuide(){
        guide=true;pointer=false;info=false;digits=""
        focused=channel?.key;inTabs=false;previewKey=null
    }
    fun step(delta:Int){
        val pool=if(pane!=0 && visible.isNotEmpty())visible else zapPool(channels,channel)
        if(pool.isEmpty())return
        val idx=pool.indexOf(channel)
        tune(pool[if(idx<0) 0 else nextIndex(idx,delta,pool.size)])
    }
    fun star(item:Service){
        if(item.station!=null)model.toggle(item.station)
        else {
            webStars=if(item.key in webStars) webStars-item.key else webStars+item.key
            prefs.edit().putStringSet("stars",webStars).apply()
        }
    }
    fun tab(i:Int){
        previewKey=null
        topFocus=i
        when(i){
            4->{draft=query;find=true}
            else->{pane=i;query="";inTabs=true;focused=selected}
        }
    }
    fun choose(pos:Int) {
        if(pos<0) tab(topFocus)
        else visible.getOrNull(pos)?.let{tune(it)}
    }
    fun navigate(name:String){
        menuFocus=-1;inTabs=false;query="";pane=0;previewKey=null;digits=""
        if(name=="Ajustes")settings=true else page=name
    }
    fun remote(e:K):Boolean{
        val down=e.action==K.ACTION_DOWN
        val activate=e.action==K.ACTION_UP && !e.isCanceled
        val code=e.keyCode
        if(menuFocus>=0){
            when(code){
                K.KEYCODE_DPAD_LEFT,K.KEYCODE_DPAD_RIGHT -> if(down)menuFocus=nextIndex(menuFocus,if(code==K.KEYCODE_DPAD_LEFT)-1 else 1,sections.size)
                K.KEYCODE_DPAD_DOWN -> if(down){menuFocus=-1;inTabs=true;topFocus=pane}
                K.KEYCODE_DPAD_CENTER,K.KEYCODE_ENTER -> if(activate)navigate(sections[menuFocus])
                K.KEYCODE_BACK -> return false
            }
            return true
        }
        if (code == K.KEYCODE_CHANNEL_UP || code == K.KEYCODE_CHANNEL_DOWN) {
            if (down) step(if (code == K.KEYCODE_CHANNEL_UP) 1 else -1)
            return true
        }
        if (code in K.KEYCODE_0..K.KEYCODE_9) {
            if (down && e.repeatCount == 0) digits = (digits + (code - K.KEYCODE_0)).takeLast(4)
            return true
        }
        if (!guide && channel?.web != null && (code == K.KEYCODE_MENU || code == K.KEYCODE_MEDIA_PLAY_PAUSE)) {
            if (down && e.repeatCount == 0) { pointer = !pointer; reveal() }
            return true
        }
        if (pointer && !guide && channel?.web != null) return false
        if(guide) {
            when(code){
                K.KEYCODE_DPAD_UP, K.KEYCODE_DPAD_DOWN -> if(down) {
                    if(inTabs && code==K.KEYCODE_DPAD_UP){menuFocus=1;return true}
                    val next=if(inTabs) { if(code==K.KEYCODE_DPAD_UP) -1 else index }
                        else cursor+if(code==K.KEYCODE_DPAD_UP) -1 else 1
                    if(next<0 || visible.isEmpty()){
                        inTabs=true;topFocus=pane;previewKey=null
                    } else {
                        inTabs=false;interacted=true
                        val row=visible[next.coerceAtMost(visible.lastIndex)]
                        focused=row.key
                        previewKey=row.key
                    }
                }
                K.KEYCODE_DPAD_LEFT, K.KEYCODE_DPAD_RIGHT -> if(down){
                    if(inTabs) topFocus=nextIndex(topFocus,if(code==K.KEYCODE_DPAD_LEFT)-1 else 1,tabs.size)
                    else if(code==K.KEYCODE_DPAD_RIGHT && e.repeatCount==0)visible.getOrNull(index)?.let{star(it)}
                    else {inTabs=true;topFocus=pane;previewKey=null}
                }
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if(activate) choose(if(inTabs) -1 else index)
                K.KEYCODE_MENU -> if(down) tab(4)
                else -> return false
            }
        } else {
            when (code) {
                K.KEYCODE_DPAD_UP, K.KEYCODE_MEDIA_NEXT -> if (down) step(1)
                K.KEYCODE_DPAD_DOWN, K.KEYCODE_MEDIA_PREVIOUS -> if (down) step(-1)
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if (activate) showGuide()
                K.KEYCODE_MENU, K.KEYCODE_DPAD_LEFT ->
                    if (down && e.repeatCount == 0) showGuide()
                K.KEYCODE_DPAD_RIGHT, K.KEYCODE_INFO -> if (down) reveal()
                K.KEYCODE_MEDIA_PLAY_PAUSE, K.KEYCODE_MEDIA_PLAY, K.KEYCODE_MEDIA_PAUSE -> {
                    if (channel?.web != null) return false
                    if (down && e.repeatCount == 0) {
                        playing = when (code) {
                            K.KEYCODE_MEDIA_PLAY -> true
                            K.KEYCODE_MEDIA_PAUSE -> false
                            else -> !playing
                        }
                        reveal()
                    }
                }
                else -> return false
            }
        }
        return true
    }
    val blocked=catalog||settings||demoMode||find
    var initialKey by remember(catalog,settings){ mutableStateOf(true) }
    SideEffect {
        activity.routeKey=when {
            page=="Início" && !settings && initialKey -> { e ->
                when(e.keyCode){
                    K.KEYCODE_DPAD_CENTER,K.KEYCODE_ENTER -> {
                        if(e.action==K.ACTION_UP && !e.isCanceled){navigate("Ao vivo")}
                        true
                    }
                    else -> { initialKey=false;false }
                }
            }
            blocked -> null
            else -> { e->remote(e) }
        }
    }
    DisposableEffect(activity){onDispose{activity.routeKey=null}}
    LaunchedEffect(state.busy){ if(!state.busy)ready=true }
    LaunchedEffect(auto){ if(auto)delay(8500);allowWeb=true }
    LaunchedEffect(channels,ready,allowWeb,blocked,selected) {
        if(!ready || blocked)return@LaunchedEffect
        val tuned=channels.filter { it.station?.tuned==true }
        if(channel==null || (!interacted && channel.web!=null && tuned.isNotEmpty())){
            val initial=tuned.firstOrNull { it.title==lastTitle } ?: tuned.firstOrNull()
                ?: if(allowWeb) channels.firstOrNull { it.web!=null } else null
            if(initial!=null)watch(initial,!guide,false)
        }
    }
    LaunchedEffect(previewKey,blocked,guide){
        val key=previewKey
        if(guide && !blocked && key!=null) {
            delay(320)
            visible.firstOrNull { it.key==key && it.key!=selected }?.let{watch(it,false)}
        }
    }
    LaunchedEffect(status,selected,blocked){
        if(blocked || channel==null)return@LaunchedEffect
        if(status=="Reproduzindo") failed.clear()
        if(status=="Sinal indisponível" && channel.station?.tuned==true){
            delay(2200)
            failed.add(channel.key)
            val next=channels.drop(currentIndex+1)+channels.take(currentIndex)
            next.firstOrNull { it.station?.tuned==true && it.key !in failed }?.let{watch(it,!guide,false)}
                ?: run { if(auto && failed.size==1)refresh++ }
        }
    }
    LaunchedEffect(digits){
        if(digits.isNotEmpty()){
            delay(950)
            channels.getOrNull((digits.toIntOrNull()?:0)-1)?.let{tune(it)}
            digits=""
        }
    }
    LaunchedEffect(counter){ if(info){delay(3300);info=false} }
    LaunchedEffect(guide,cursor,visible,blocked){
        if(guide && !blocked && cursor in visible.indices){
            val rows=listState.layoutInfo.visibleItemsInfo
            if(rows.none { it.index==cursor && it.offset>=0 && it.offset+it.size<=listState.layoutInfo.viewportEndOffset })
                listState.scrollToItem((cursor-2).coerceAtLeast(0))
        }
    }
    AutomaticChannels(model,auto && !state.locked,refresh+extraRefresh,extra,
        channel?.key?.takeIf { status=="Reproduzindo" }) { sync=it }
    if(demoMode){ Video(demo){demoMode=false};return }
    if(settings){
        BackHandler{settings=false}
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)){
            Action("‹  Voltar"){settings=false}
            Text("Ao vivo → Brazuca verifica o ZIP do Vikings e quatro índices comunitários. Sem lista compatível, mostra apenas canais da sintonia local. Nenhum script é executado.",color=Fog)
            Text("Ajustes",fontSize=26.sp,fontWeight=FontWeight.Bold)
            Text("O app consulta listas do GitHub e verifica os canais pela internet. As listas ficam neste aparelho.",color=Fog)
            Action(if(auto) "Atualização automática ligada" else "Atualização automática desligada"){
                auto=!auto;prefs.edit().putBoolean("sync",auto).apply()
            }
            Action("Atualizar agora",enabled=!state.locked) {refresh++;settings=false}
            if(state.message.isNotBlank()) Text(state.message,color=Sea)
            if(state.locked)Action("Tentar abrir novamente"){model.reload()}
            Action("Teste local de imagem e som"){demoMode=true}
            HorizontalDivider(color=Rail)
            ImportPanel(model,state)
        }
        return
    }
    LaunchedEffect(auto,refresh) {
        if(auto || refresh>0) do {
            model.refreshLists()
            if(!auto) break
            delay(REFRESH_MS)
        } while(true)
    }
    Cinema(lib, {initialKey=false}, {navigate("Ao vivo")}, {settings=true},page,::navigate,!guide,menuFocus){
    BackHandler(guide && pane==0 && !inTabs && query.isBlank()){navigate("Início")}
    if(find)AlertDialog(onDismissRequest={find=false},
        title={Text("Buscar canal")},
        text={OutlinedTextField(draft,{draft=it},singleLine=true,label={Text("Nome do canal")})},
        confirmButton={Button(onClick={find=false;query=draft.trim();inTabs=false;pane=0;focused=null}){Text("Mostrar")}},
        dismissButton={TextButton(onClick={query="";find=false;pane=0;inTabs=false}){Text("Limpar")}})
    BackHandler(!guide||pane!=0||inTabs||query.isNotBlank()){
        when{
            menuFocus>=0->{menuFocus=-1;inTabs=false}
            pointer->{pointer=false;reveal()}
            !guide->showGuide()
            else->{pane=0;inTabs=false;query="";focused=selected;previewKey=null}
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Night).safeDrawingPadding()){
        val wide=maxWidth>=565.dp && maxWidth>maxHeight
        val pad=if(wide)(maxWidth*.036f).coerceAtMost(55.dp) else 12.dp
        val top=54.dp
        val gap=if(wide)(maxWidth*.02f).coerceAtMost(30.dp) else 9.dp
        val side=if(wide)(maxWidth*.302f).coerceIn(220.dp,533.dp) else maxWidth-pad*2
        val left=if(wide)pad+side+gap else pad
        val videoW=maxWidth-left-pad
        val cap=if(wide)42.dp else 39.dp
        val videoH=if(wide)minOf(videoW*9/16,(maxHeight-top-cap-pad*.8f).coerceAtLeast(90.dp))
            else minOf(videoW*9/16,maxHeight*.29f)
        val listTop=if(wide)top else top+videoH+cap+gap
        val listHeight=if(wide) videoH+cap else (maxHeight-listTop).coerceAtLeast(10.dp)
        val expand={ channel?.let { tune(it) }; Unit }
        val stage=if(guide)Modifier.offset(left,top).size(videoW,videoH) else Modifier.fillMaxSize()
        if(guide){
            Filters(wide,pane,if(inTabs && menuFocus<0)topFocus else -1){tab(it)}
            val hint=wide && listHeight>305.dp
            val rowHeight=if(wide)((listHeight-38.dp-(if(hint)36.dp else 0.dp))/7).coerceIn(42.dp,68.dp) else 55.dp
            Column(Modifier.offset(pad,listTop).width(side).height(listHeight)) {
                Box(Modifier.fillMaxWidth().height(36.dp).background(Night),contentAlignment=Alignment.Center){
                    Text(when{query.isNotBlank()->"Busca • "+query;pane==1->"Favoritos";pane==2->"Regionais";pane==3->"Cultura";pane==5->"Brazuca • TV aberta"
                        else->"Lista de canais"},fontSize=17.sp,color=Color.White,fontWeight=FontWeight.Bold,maxLines=1)
                }
                if(pane==5)Text(vikings,fontSize=12.sp,color=Sea,modifier=Modifier.padding(bottom=4.dp))
                LazyColumn(Modifier.weight(1f).fillMaxWidth().background(Night),state=listState,
                    verticalArrangement=Arrangement.spacedBy(4.dp)){
                    itemsIndexed(visible,key={_,row->row.key}){i,row->
                        ChannelLine(row,channels.indexOf(row)+1,cursor==i,row.key==selected,row.key in starred,rowHeight,
                            {inTabs=false;if(channel==row)tune(row) else watch(row,false)},{star(row)})
                    }
                    if(visible.isEmpty())item{
                        Text(when{query.isNotBlank()->"Nenhum canal encontrado."
                            pane==5 && fetching->"Consultando o índice Brazuca…"
                            pane==5 && names.isEmpty()->"Índice indisponível. Reabra o filtro para tentar novamente."
                            pane==5->"Nenhum sinal correspondente confirmado até agora."
                            pane==1->"Marque a estrela de um canal para vê-lo aqui."
                            sync.isNotBlank()->sync
                            else->"Nenhum canal disponível nesta categoria."},color=Fog,modifier=Modifier.padding(15.dp))
                    }
                }
                if(hint)Box(Modifier.fillMaxWidth().height(36.dp).clickable{tab(4)},contentAlignment=Alignment.CenterStart){
                    Text("MENU  Buscar    ·    ↑  Categorias",color=Color.White,fontSize=14.sp,maxLines=1)
                }
            }
        }
        Box(stage.then(if(guide) Modifier.clip(RoundedCornerShape(topStart=14.dp,topEnd=14.dp)) else Modifier).background(Color.Black)){
            if(channel==null) Waiting(sync)
            else if(channel.web?.embedded==false) ProviderCard(channel.web)
            else if(channel.web!=null){
                key(channel.key,retry){ OfficialPlayer(channel.web,!guide){guide=true;pointer=false} }
            }else{
                LiveSurface(channel,playing,retry){status=it}
            }
            if(channel!=null && guide)Box(Modifier.fillMaxSize().clickable(onClickLabel="Tela cheia",onClick=expand))
        }
        if(guide){
            Box(Modifier.offset(left,top+videoH).size(videoW,cap).clip(RoundedCornerShape(bottomStart=14.dp,bottomEnd=14.dp))){
                Caption(channel,if(playing)status else "Pausado",wide,expand)
            }
        }
        if (!guide && channel != null) {
            if (pointer) Text("Cursor  ·  Voltar para sair", color = Sea, modifier = Modifier.align(Alignment.TopEnd)
                .padding(10.dp).background(Night,RoundedCornerShape(8.dp)).padding(8.dp))
            if (channel.web == null) {
                val move by rememberUpdatedState<(Int) -> Unit> { step(it) }
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    var dy = 0f
                    detectVerticalDragGestures(onDragStart = { dy = 0f },
                        onDragEnd = { if (kotlin.math.abs(dy) > 50.dp.toPx()) move(if (dy < 0) 1 else -1) }
                    ) { change, amount -> change.consume(); dy += amount }
                }.clickable { if (info) showGuide() else reveal() })
            }
            if (info || !playing || status == "Sinal indisponível") {
                Box(Modifier.align(Alignment.BottomCenter)) {
                    InfoStrip(channel, currentIndex + 1, if (channel.web != null) "Menu ou ▶❚❚  ·  Cursor" else if (!playing) "Pausado" else status, wide,
                        { showGuide() }, { step(-1) }, { step(1) })
                }
            } else if (channel.web != null) {
                Text("Guia", color = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    .background(Color(0x99091119), RoundedCornerShape(20.dp)).clickable { showGuide() }.padding(12.dp, 6.dp))
            }
        }
        if (digits.isNotEmpty()) Text(digits, fontSize = 32.sp, color = Sea, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).background(Night).padding(16.dp))
    }
}

}
