package com.bananalab.lite;
import java.util.*;
/** What Banana hears while it watches: the phrases the phone's own speech recogniser returns, each with the moment it was heard.
 *  The recogniser belongs to the phone's maker or to Google, not to Banana; here only its results are kept and tidied. */
final class WatchEars{
 static final int MAX=1500;final List<Subtitles.Cue> heard=new ArrayList<>();int failures;String stopped="";boolean onDevice;
 /** Adds a phrase heard at a moment (milliseconds since watching began). Empty results and an exact repeat of the last phrase are left out. */
 void add(long time,String text){String t=text==null?"":text.replaceAll("\\s+"," ").trim();if(t.isEmpty()||heard.size()>=MAX)return;if(!heard.isEmpty()&&heard.get(heard.size()-1).text.equalsIgnoreCase(t))return;heard.add(new Subtitles.Cue(Math.max(0,time),t));failures=0;}
 /** What to do after the recogniser reports a problem, by its code (the numbers are Android's): "again" to keep listening, or the reason to stop, in words. Silence and no-match are normal and never stop it. */
 String after(int error){if(error==6||error==7)return "again";/* speech timeout, no match */failures++;if(error==9)return stop("falta el permiso de micrófono");if(error==12||error==13)return stop("el reconocedor del teléfono no tiene el idioma disponible");if(error==5)return failures>=3?stop("el reconocedor del teléfono rechazó el pedido varias veces"):"again";if(failures>=8)return stop(error==2||error==1||error==4?"el reconocedor necesita conexión y no la consiguió":"el reconocedor del teléfono falló varias veces seguidas (código "+error+")");return "again";}
 String stop(String reason){stopped=reason;return reason;}
 String document(){return Subtitles.document(heard);}
 /** A few lines for the report: how much was heard, how, and its beginning. */
 String summary(boolean asked,boolean permitted){if(!asked)return "No escuché: me pediste mirar sin escuchar.";if(!permitted)return "No escuché: no tengo permiso de micrófono.";StringBuilder out=new StringBuilder();if(heard.isEmpty())out.append("No llegué a entender nada de lo que se dijo"+(stopped.isEmpty()?" (el reconocedor de voz del teléfono no devolvió texto; necesita que el video suene por el parlante, a buen volumen).":": "+stopped+"."));else{out.append("Escuché "+heard.size()+" frase"+(heard.size()==1?"":"s")+" hasta el minuto "+Subtitles.time(Subtitles.length(heard))+", con el reconocedor de voz del teléfono"+(onDevice?" funcionando dentro del aparato":"; puede haber enviado el audio a su servicio en internet")+". Lo guardé en la biblioteca con sus tiempos: preguntame sobre lo que se dijo.");String doc=document();out.append("\nEmpieza así: ").append(doc.length()>320?doc.substring(0,320)+"…":doc);if(!stopped.isEmpty())out.append("\nDejé de escuchar antes de terminar: ").append(stopped).append('.');}return out.append("\nEl reconocimiento de voz no es mío y se equivoca, sobre todo con términos técnicos.").toString();}
}
