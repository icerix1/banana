package com.bananalab.lite;
import android.content.Context;import org.json.*;
import java.util.*;
/** Turns the user's verdicts on earlier answers into remembered decisions of the reader: an answer marked wrong weighs against
 *  choosing that sentence for that question again, at once and without training; one marked right weighs for it. */
final class LectorVerdicts{
 static final int MAX=60;private static String built="";
 /** Every judged prompt of one stored answer: with its neighbour and title, with the title, and alone. */
 static List<int[]> prompts(BananaTransformer m,JSONObject row)throws Exception{List<int[]> out=new ArrayList<>();String q=Lector.plainQuestion(row.getString("question")),sentence=row.getString("sentence"),title=row.optString("title",null),previous=null;JSONArray around=row.optJSONArray("context");int target=row.optInt("target",-1);if(around!=null&&target>0&&target<around.length())previous=around.getString(target-1);
  for(int[] p:new int[][]{Lector.pair(m,title,previous,sentence,q),Lector.pair(m,title,null,sentence,q),Lector.pair(m,null,null,sentence,q)})if(p!=null)out.add(p);return out;}
 /** The memory for the given judged answers (newest last); null when none is judged. */
 static LectorMemory build(BananaTransformer m,JSONArray rows)throws Exception{List<JSONObject> judged=new ArrayList<>();for(int i=0;i<rows.length();i++)if(!rows.getJSONObject(i).optString("verdict").isEmpty())judged.add(rows.getJSONObject(i));if(judged.isEmpty())return null;LectorMemory memory=new LectorMemory(m.d,MAX*3);memory.close=Lector.VERDICT_CLOSE;LectorMemory old=Lector.verdicts;Lector.verdicts=null;try{for(JSONObject row:judged.subList(Math.max(0,judged.size()-MAX),judged.size())){boolean good=row.getString("verdict").equals("bien");for(int[] p:prompts(m,row))memory.add(Lector.state(m,p),good);}}catch(Exception e){Lector.verdicts=old;throw e;}return memory;}
 /** Makes the reader use the current verdicts; rebuilt only when the verdicts or the reader's weights changed. */
 static synchronized void apply(Context c,BananaTransformer m){try{JSONArray rows=RealExam.rows(c);StringBuilder key=new StringBuilder(ModelDepot.revision(c,"reader"));for(int i=0;i<rows.length();i++){JSONObject r=rows.getJSONObject(i);if(!r.optString("verdict").isEmpty())key.append('|').append(r.optLong("time")).append(r.getString("verdict"));}String now=key.toString();if(now.equals(built))return;Lector.verdicts=build(m,rows);built=now;}catch(Throwable e){Lector.verdicts=null;built="";}}
 static String summary(){LectorMemory v=Lector.verdicts;return v==null?"":"Recuerdo "+v.size+" decisiones de respuestas que calificaste.";}
}
