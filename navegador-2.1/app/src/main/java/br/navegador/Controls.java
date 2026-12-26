package br.navegador;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class Controls {
 final MainActivity a;
 final SharedPreferences prefs;
 final ArrayList<String> tabs=new ArrayList<>();
 int current;
 boolean ready;
 String waiting;
 Controls(MainActivity activity){
  a=activity;prefs=a.getSharedPreferences("voz23",0);
  tabs.add(MainActivity.HOME);
 }
 void loaded(){
  ready=true;
  if(waiting!=null&&!a.isDestroyed()){String u=waiting;waiting=null;a.go(u);}
 }
 boolean valid(String u){
  return u!=null&&u.length()<=8192&&MainActivity.isWeb(Uri.parse(u))&&!a.isAd(Uri.parse(u))&&!MainActivity.RUIM.matcher(u).find();
 }
 boolean saveable(String u){
  return valid(u)&&u.length()<2048&&!MainActivity.accountPage(Uri.parse(u))&&!u.toLowerCase(Locale.ROOT).matches(".*[?&#](token|access_token|code|password|signature|auth)=.*");
 }
 void remember(String u){
  if(a.privateMode||!prefs.getBoolean("history",false)||!saveable(u))return;
  Uri uri=Uri.parse(u);
  add("recent",uri.buildUpon().clearQuery().fragment(null).build().toString(),40);
 }
 void add(String k,String s,int limit){
  LinkedHashSet<String> set=new LinkedHashSet<>();set.add(s);
  set.addAll(Arrays.asList(prefs.getString(k,"").split("\n")));set.remove("");
  ArrayList<String> list=new ArrayList<>(set);
  prefs.edit().putString(k,android.text.TextUtils.join("\n",list.subList(0,Math.min(limit,list.size())))).apply();
 }
 void list(String key,String title){
  String raw=prefs.getString(key,"");
  if(raw.isEmpty()){a.toast("Lista vazia");return;}
  String[] urls=raw.split("\n");
  new AlertDialog.Builder(a).setTitle(title).setItems(urls,(d,i)->{
   String u=urls[i];
   new AlertDialog.Builder(a).setTitle(Uri.parse(u).getHost()).setItems(new String[]{"Abrir","Remover"},(dlg,n)->{
    if(n==0){if(valid(u))a.go(u);else a.toast("Destino bloqueado");}
    else{List<String> copy=new ArrayList<>(Arrays.asList(urls));copy.remove(i);prefs.edit().putString(key,android.text.TextUtils.join("\n",copy)).apply();}
   }).show();
  }).show();
 }
 void favorites(boolean save){
  String u=a.web.getUrl();
  if(save&&!saveable(u)){a.toast("Abra uma página pública antes de salvar");return;}
  String[] folders={"Geral","Vídeos","Leitura"};
  new AlertDialog.Builder(a).setTitle(save?"Salvar em":"Favoritos").setItems(folders,(d,i)->{
   if(save){add("folder"+i,u,60);a.toast("Salvo em "+folders[i]);}else list("folder"+i,folders[i]);
  }).show();
 }
 void shortcuts(){
  String u=a.web.getUrl();
  String[] names=new String[7];for(int i=1;i<=7;i++)names[i-1]="Posição "+(i+1)+" • "+prefs.getString("name"+i,"Original");
  new AlertDialog.Builder(a).setTitle("Editar atalhos").setItems(names,(d,n)->{
   int id=n+1;
   AlertDialog.Builder dialog=new AlertDialog.Builder(a).setTitle(names[n]).setNegativeButton("Cancelar",null)
     .setNeutralButton("Restaurar",(x,j)->{prefs.edit().remove("name"+id).remove("url"+id).apply();a.go(MainActivity.HOME);});
   if(saveable(u)){
    EditText field=new EditText(a);field.setSingleLine(true);field.setText(Uri.parse(u).getHost());field.selectAll();
    dialog.setView(field).setPositiveButton("Usar esta página",(x,j)->{
     String name=field.getText().toString().trim();if(name.isEmpty())return;
     prefs.edit().putString("name"+id,name.substring(0,Math.min(16,name.length()))).putString("url"+id,u).apply();
     a.go(MainActivity.HOME);
    });
   }else dialog.setMessage("Abra o site desejado e volte a este menu para fixá-lo.");
   dialog.show();
  }).show();
 }
 void home(){
  if(a.privateMode){a.js("document.getElementById('d').textContent='Sessão privada'");return;}
  for(int i=1;i<=7;i++){
   String u=prefs.getString("url"+i,"");
   if(valid(u))a.js("custom("+i+","+JSONObject.quote(prefs.getString("name"+i,"Site"))+","+JSONObject.quote(u)+")");
  }
 }
 void switchTabs(){
  String here=a.web.getUrl();tabs.set(current,saveable(here)?here:MainActivity.HOME);
  List<String> items=new ArrayList<>();
  for(int i=0;i<tabs.size();i++)items.add((i==current?"● ":"")+(MainActivity.HOME.equals(tabs.get(i))?"Início":tabs.get(i)));
  if(tabs.size()<5)items.add("Nova aba");
  items.add("Fechar aba atual");
  new AlertDialog.Builder(a).setTitle("Abas • recarregar ao alternar").setItems(items.toArray(new String[0]),(d,i)->{
   if(i==current)return;
   if(i==items.size()-1){tabs.remove(current);if(tabs.isEmpty())tabs.add(MainActivity.HOME);current=Math.min(current,tabs.size()-1);}
   else{if(i==tabs.size())tabs.add(MainActivity.HOME);current=i;}
   a.clearAfterLoad=true;a.go(tabs.get(current));
  }).show();
 }
 void menu(){
  String[] items={"Início","Pesquisar ou digitar endereço","Abas","Favoritos","Salvar favorito","Editar atalhos","Histórico","Sessão privada","Zoom do texto","Velocidade do cursor","Modo leitura","Privacidade","Armazenamento","Ajuda de voz"};
  if(a.privateMode)items=new String[]{"Início","Pesquisar ou digitar endereço","Encerrar sessão privada","Zoom do texto","Modo leitura"};
  new AlertDialog.Builder(a).setTitle(a.privateMode?"Privado":"Navegador Voz 2.3").setItems(items,(d,i)->{
   if(a.privateMode&&i==2){a.finish();return;}
   if(a.privateMode&&i>2)i=i==3?8:10;
   switch(i){
    case 0:a.go(MainActivity.HOME);break;
    case 1:a.ask();break;
    case 2:switchTabs();break;
    case 3:favorites(false);break;
    case 4:favorites(true);break;
    case 5:shortcuts();break;
    case 6:history();break;
    case 7:a.startActivity(new Intent(a,PrivateActivity.class));break;
    case 8:case 9:adjust(i==8);break;
    case 10:reader();break;
    case 11:privacy();break;
    case 12:Espaco.dialog(a,a.web);break;
    case 13:new AlertDialog.Builder(a).setTitle("Voz e controle remoto").setMessage("Em vídeo ou áudio HTML5, tente reproduzir, pausar, avançar ou voltar 10 segundos. A busca da Alexa depende do Fire TV. Para digitar, abra Pesquisar.").setPositiveButton("OK",null).show();break;
   }
  }).show();
 }
 void history(){
  boolean enabled=prefs.getBoolean("history",false);
  new AlertDialog.Builder(a).setTitle("Histórico local • até 40 endereços").setItems(new String[]{"Ver histórico",enabled?"Desativar registro":"Ativar registro","Apagar histórico"},(d,i)->{
   if(i==0)list("recent","Histórico");else if(i==1)prefs.edit().putBoolean("history",!enabled).apply();
   else{prefs.edit().remove("recent").apply();a.web.clearHistory();a.toast("Histórico apagado");}
  }).show();
 }
 void privacy(){
  boolean cookies=prefs.getBoolean("third",false);
  new AlertDialog.Builder(a).setTitle("Privacidade").setItems(new String[]{cookies?"Bloquear cookies de terceiros":"Permitir cookies de terceiros","Limpar cookies e dados de sites"},(d,i)->{
   if(i==0){prefs.edit().putBoolean("third",!cookies).apply();CookieManager.getInstance().setAcceptThirdPartyCookies(a.web,!cookies);a.toast("Recarregue a página para aplicar");}
   else new AlertDialog.Builder(a).setTitle("Encerrar sessões e apagar os dados dos sites?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(x,n)->{
    a.go(MainActivity.HOME);a.web.clearCache(true);WebStorage.getInstance().deleteAllData();CookieManager.getInstance().removeAllCookies(ok->a.toast("Dados apagados"));
   }).show();
  }).show();
 }
 void adjust(boolean zoom){
  String[] options=zoom?new String[]{"80%","100%","125%","150%","180%"}:new String[]{"Lento","Normal","Rápido"};
  new AlertDialog.Builder(a).setTitle(zoom?"Zoom do texto":"Cursor").setItems(options,(d,i)->{
   int value=zoom?new int[]{80,100,125,150,180}[i]:new int[]{60,100,165}[i];
   if(zoom)a.web.getSettings().setTextZoom(value);
   if(!a.privateMode)prefs.edit().putInt(zoom?"zoom":"speed",value).apply();
  }).show();
 }
 void reader(){
  if(a.home())return;
  a.web.evaluateJavascript("(()=>{let e=document.querySelector('article,main,[role=main]')||document.body;return e?e.innerText.slice(0,45000):''})()",raw->{
   if(a.isFinishing()||a.isDestroyed())return;
   try{String body=new JSONArray("["+raw+"]").getString(0);
    if(body.trim().isEmpty()){a.toast("Nenhum texto disponível");return;}
    new AlertDialog.Builder(a).setTitle("Leitura").setMessage(body).setPositiveButton("Fechar",null).show();
   }catch(Exception e){a.toast("Leitura indisponível");}
  });
 }
}
