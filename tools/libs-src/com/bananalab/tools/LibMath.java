package com.bananalab.tools;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Scriptable;
/** Own bridge to Rhino (MPL-2.0), the JavaScript interpreter that runs Algebrite (MIT), a computer algebra program: expressions in, exact results out. Rules, not a model.
 *  The script is interpreted (Android cannot load JVM classes made on the fly), has no access to Java or to files, and is stopped when it takes too long. */
public final class LibMath{
 static final class Late extends Error{Late(){super("late");}}
 static volatile long deadline;static Scriptable scope;
 static final ContextFactory FACTORY=new ContextFactory(){
  protected Context makeContext(){Context c=super.makeContext();c.setOptimizationLevel(-1);c.setLanguageVersion(Context.VERSION_ES6);c.setInstructionObserverThreshold(20000);return c;}
  protected void observeInstructionCount(Context c,int count){if(System.currentTimeMillis()>deadline)throw new Late();}
  protected boolean hasFeature(Context c,int feature){return feature==Context.FEATURE_ENHANCED_JAVA_ACCESS?false:super.hasFeature(c,feature);}};
 public static synchronized boolean ready(){return scope!=null;}
 /** Loads the algebra script once. Returns "" or what went wrong. */
 public static synchronized String load(final String script,int millis){final String[] out={"late"};work(new Runnable(){public void run(){Context c=FACTORY.enterContext();try{Scriptable s=c.initSafeStandardObjects();c.evaluateString(s,"var window=this;var console={log:function(){},warn:function(){},error:function(){},info:function(){}};","start",1,null);c.evaluateString(s,script,"algebra",1,null);scope=s;out[0]="";}catch(Throwable e){out[0]=String.valueOf(e);}finally{Context.exit();}}},millis);return out[0];}
 /** One expression in the algebra program's own notation; the printed result, or a text that starts with "!" when it failed or took longer than allowed. */
 public static synchronized String run(final String expression,int millis){if(scope==null)return "!not loaded";if(!expression.matches("[0-9a-zA-Z+\\-*/^()\\[\\],.= ]{1,600}"))return "!not an expression";final String[] out={"!late"};final Scriptable s=scope;
  work(new Runnable(){public void run(){Context c=FACTORY.enterContext();try{Object r=c.evaluateString(s,"Algebrite.clearall();Algebrite.run(\""+expression+"\")","ask",1,null);out[0]=Context.toString(r);}catch(Late e){out[0]="!late";}catch(Throwable e){out[0]="!"+e;}finally{Context.exit();}}},millis);
  if(out[0].startsWith("!"))scope=null;return out[0];}
 /** Runs with a deep stack (the script recurses a lot) and a time limit checked by the interpreter itself. */
 static void work(Runnable r,int millis){deadline=System.currentTimeMillis()+millis;Thread t=new Thread(null,r,"banana-math",16L<<20);t.start();try{t.join(millis+4000L);}catch(InterruptedException e){deadline=0;Thread.currentThread().interrupt();try{t.join(3000);}catch(InterruptedException again){}}}
}
