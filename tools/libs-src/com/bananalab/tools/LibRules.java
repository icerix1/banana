package com.bananalab.tools;
import alice.tuprolog.Prolog;
import alice.tuprolog.SolveInfo;
import alice.tuprolog.Theory;
import alice.tuprolog.Var;
import alice.tuprolog.InvalidTheoryException;
import alice.tuprolog.MalformedGoalException;
/** Own bridge to tuProlog (LGPL-2.1): facts and rules in, the answers that follow from them out. Logic, not a model.
 *  Only the basic and ISO predicates are loaded: the libraries that reach Java objects, files, sockets and threads are left out. */
public final class LibRules{
 /** Lines: «yes» or «no» first; then one line per answer with «Name=value» separated by tabs; «more» when there were more answers than asked. A text that starts with "!" when it cannot be done: «!theory line message», «!goal», «!late». */
 public static String run(final String theory,final String goal,final int most,int millis){final String[] out={"!late"};final Prolog[] engine={null};
  Thread t=new Thread(null,new Runnable(){public void run(){try{Prolog p=new Prolog(new String[]{"alice.tuprolog.lib.BasicLibrary","alice.tuprolog.lib.ISOLibrary"});engine[0]=p;p.setTheory(new Theory(theory));SolveInfo info=p.solve(goal);if(!info.isSuccess()){out[0]=info.isHalted()?"!late":"no";return;}StringBuilder s=new StringBuilder("yes");int n=0;
    while(true){StringBuilder line=new StringBuilder();for(Var v:info.getBindingVars()){if(v.getName().startsWith("_"))continue;line.append(line.length()>0?"\t":"").append(v.getName()).append('=').append(v.getTerm());}if(line.length()>0)s.append('\n').append(line);if(++n>=most){if(p.hasOpenAlternatives())s.append("\nmore");break;}if(!p.hasOpenAlternatives())break;info=p.solveNext();if(!info.isSuccess())break;}
    out[0]=s.toString();}catch(InvalidTheoryException e){out[0]="!theory "+e.line+" "+e.getMessage();}catch(MalformedGoalException e){out[0]="!goal";}catch(Throwable e){out[0]="!"+e;}}},"banana-rules",8L<<20);
  t.start();try{t.join(millis);}catch(InterruptedException e){Thread.currentThread().interrupt();}if(t.isAlive()){Prolog p=engine[0];if(p!=null)p.solveHalt();try{t.join(2000);}catch(InterruptedException e){Thread.currentThread().interrupt();}return "!late";}return out[0];}
}
