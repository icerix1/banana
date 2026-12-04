package com.bananalab.tools;
import org.jsoup.Jsoup;import org.jsoup.nodes.*;import org.jsoup.select.*;
import java.util.*;
/** Own bridge to jsoup: the readable text of an HTML page, its title, links and code blocks, as JSON.
 *  jsoup builds the same tree a browser would from broken or old-style HTML and knows every named character. */
public final class LibPage{
 static final Set<String> HIDDEN=new HashSet<>(Arrays.asList("head","script","style","noscript","svg","nav","footer","header","aside","form","template","iframe","button","select","dialog"));
 static final Set<String> BLOCK=new HashSet<>(Arrays.asList("p","div","li","br","h1","h2","h3","h4","h5","h6","tr","section","main","article","blockquote","ul","ol","table","pre","dt","dd","figcaption","hr","td","th"));
 static String quote(String s){StringBuilder b=new StringBuilder("\"");for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"'||c=='\\')b.append('\\').append(c);else if(c=='\n')b.append("\\n");else if(c<32||c==0x2028||c==0x2029)b.append(String.format("\\u%04x",(int)c));else b.append(c);}return b.append('"').toString();}
 static final class Text implements NodeVisitor{
  final StringBuilder out=new StringBuilder();boolean line,space;final int limit;Text(int limit){this.limit=limit;}
  public void head(Node node,int depth){if(out.length()>=limit)return;if(node instanceof TextNode){String t=((TextNode)node).getWholeText();for(int i=0;i<t.length();i++){char c=t.charAt(i);if(c=='﻿')continue;if(Character.isWhitespace(c)||c==' '){space=true;continue;}if(c<32)continue;if(out.length()>0){if(line)out.append('\n');else if(space)out.append(' ');}line=false;space=false;out.append(c);}}else if(node instanceof Element){if(BLOCK.contains(((Element)node).normalName())){line=true;space=false;}else space=space||false;}}
  public void tail(Node node,int depth){if(node instanceof Element&&BLOCK.contains(((Element)node).normalName())){line=true;space=false;}}
 }
 static String text(Element e,int limit){Text t=new Text(limit);NodeTraversor.traverse(t,e);return t.out.toString();}
 /** {"ok":true,"title":…,"text":…,"main":true|false,"links":[…],"code":[…]}; text keeps one line per block of the page. */
 public static String page(String html,String address){
  try{
   Document d=Jsoup.parse(html,address==null?"":address);String title=d.title().trim();if(title.length()>512)title=title.substring(0,512);
   List<String> code=new ArrayList<>();for(Element pre:d.select("pre")){if(code.size()>=24)break;if(pre.closest("script,style,template")!=null)continue;for(Element br:pre.select("br"))br.after(new TextNode("\n"));String body=pre.wholeText();if(body.trim().length()<40)continue;if(body.length()>6000)body=body.substring(0,6000);String note="";Element before=pre.previousElementSibling();if(before==null&&pre.parent()!=null)before=pre.parent().previousElementSibling();if(before!=null&&!before.normalName().equals("pre")){String said=before.text().trim();int cut=said.lastIndexOf(". ",Math.max(0,said.length()-3));if(cut>=0&&said.length()-cut>24)said=said.substring(cut+1).trim();if(said.length()>400)said=said.substring(said.length()-400);note=said.replace("*/"," ");}code.add((note.length()>=12?"// Según la página: "+note+"\n":"")+body);}
   List<String> chrome=new ArrayList<>();for(Element a:d.select("nav a[href],footer a[href],header a[href],aside a[href]"))if(chrome.size()<400)chrome.add(a.attr("href"));
   for(String tag:HIDDEN)d.select(tag).remove();d.select("[hidden],[aria-hidden=true],[style~=(?i)display\\s*:\\s*none]").remove();
   Element body=d.body();if(body==null)return "{\"ok\":false,\"message\":\"sin cuerpo\"}";Element chosen=null;int best=0;for(Element e:d.select("main,article,[role=main]")){int n=e.text().length();if(n>best){best=n;chosen=e;}}boolean main=chosen!=null&&best>=40;if(!main)chosen=body;
   String reader="jsoup";
   /* No <main> or <article>: Readability4J (the rules of Firefox's reading view) picks the block that holds the article and leaves menus, comments and adverts out. */
   if(!main)try{net.dankito.readability4j.Article found=new net.dankito.readability4j.Readability4J(address==null||address.isEmpty()?"https://localhost/":address,html).parse();Element article=found.getArticleContent();if(article!=null){for(String tag:HIDDEN)article.select(tag).remove();int whole=body.text().length(),part=article.text().length();if(part>=250&&part*5>=whole&&part<whole){chosen=article;main=true;reader="readability4j";}}}catch(Throwable e){reader="jsoup ("+e.getClass().getSimpleName()+")";}
   String text=text(chosen,16000000);List<String> links=new ArrayList<>(),side=new ArrayList<>();for(Element a:chosen.select("a[href]"))if(links.size()<400)links.add(a.attr("href"));if(main)for(Element a:body.select("a[href]"))if(side.size()<400&&!links.contains(a.attr("href")))side.add(a.attr("href"));
   StringBuilder out=new StringBuilder("{\"ok\":true,\"title\":").append(quote(title)).append(",\"main\":").append(main).append(",\"reader\":").append(quote(reader)).append(",\"text\":").append(quote(text));
   out.append(",\"links\":[");int n=0;for(List<String> group:Arrays.asList(links,side,chrome))for(String href:group){if(href.length()>2000||n>=400)continue;if(n++>0)out.append(',');out.append(quote(href));}
   out.append("],\"code\":[");for(int i=0;i<code.size();i++){if(i>0)out.append(',');out.append(quote(code.get(i)));}return out.append("]}").toString();
  }catch(Throwable e){return "{\"ok\":false,\"message\":"+quote(String.valueOf(e.getMessage()))+"}";}
 }
}
