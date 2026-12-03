package com.bananalab.tools;
import org.tartarus.snowball.ext.spanishStemmer;
/** Own bridge to the Snowball Spanish stemmer (BSD): words in, their roots out. Rules, not a model. */
public final class LibWords{
 /** Roots of the words of a text separated by spaces, in the same order and also separated by spaces. */
 public static synchronized String stems(String words){spanishStemmer s=new spanishStemmer();StringBuilder out=new StringBuilder();for(String w:words.split(" ")){if(out.length()>0)out.append(' ');if(w.isEmpty())continue;s.setCurrent(w);s.stem();out.append(s.getCurrent());}return out.toString();}
}
