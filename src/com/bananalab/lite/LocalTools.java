package com.bananalab.lite;
import android.content.Context;
/** Exact helpers tried before the search and the models: calendar, unit table, dictionary, spelling list, synonyms, verb forms and the facts kept in the app (Wikipedia openings, Wikidata tables). Each returns null when the message is not for it. */
final class LocalTools {
 static String reply(Context c,String message){
  if(message==null||message.trim().isEmpty()||message.length()>2400)return null;String out;
  try{if((out=LocalDates.reply(message))!=null)return out;if((out=LocalUnits.reply(message))!=null)return out;if((out=Palabras.reply(c,message))!=null)return out;if((out=Conjugador.reply(c,message))!=null)return out;if((out=Lengua.reply(c,message))!=null)return out;if((out=Saber.reply(c,message))!=null)return out;}catch(RuntimeException e){return null;}
  return null;
 }
}
