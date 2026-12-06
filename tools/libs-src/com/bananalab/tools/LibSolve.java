package com.bananalab.tools;
import java.util.*;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.variables.IntVar;
/** Own bridge to Choco Solver (BSD 4-Clause, IMT Atlantique): whole numbers with ranges and conditions in, the values that satisfy them out. Systematic search, not a model.
 *  Problem lines: «var name low high» · «con expression relation expression» (= != < <= > >=) · «all expression, expression…» (all different) · «max expression» or «min expression». Expressions: whole numbers, names, + - * / % and brackets. */
public final class LibSolve{
 static final class Reader{final String s;int at;final Model model;final Map<String,IntVar> vars;Reader(String s,Model m,Map<String,IntVar> v){this.s=s.replace(" ","");model=m;vars=v;}
  char peek(){return at<s.length()?s.charAt(at):0;}
  ArExpression sum(){ArExpression v=product();while(peek()=='+'||peek()=='-'){char op=s.charAt(at++);ArExpression w=product();v=op=='+'?v.add(w):v.sub(w);}return v;}
  ArExpression product(){ArExpression v=unary();while(peek()=='*'||peek()=='/'||peek()=='%'){char op=s.charAt(at++);ArExpression w=unary();v=op=='*'?v.mul(w):op=='/'?v.div(w):v.mod(w);}return v;}
  ArExpression unary(){if(peek()=='-'){at++;return unary().neg();}if(peek()=='('){at++;ArExpression v=sum();if(peek()!=')')throw new IllegalArgumentException("bracket");at++;return v;}int from=at;
   if(Character.isDigit(peek())){while(Character.isDigit(peek()))at++;if(at-from>9)throw new IllegalArgumentException("big");return model.intVar(Integer.parseInt(s.substring(from,at)));}
   while(Character.isLetterOrDigit(peek())||peek()=='_')at++;if(at==from)throw new IllegalArgumentException("expression");IntVar v=vars.get(s.substring(from,at));if(v==null)throw new IllegalArgumentException("unknown "+s.substring(from,at));return v;}
  ArExpression all(){ArExpression v=sum();if(at<s.length())throw new IllegalArgumentException("expression");return v;}}
 /** Lines: one per solution with «name=value» separated by tabs (at most «most»); «more» when the search could go on; «best» before the solution when something was maximized or minimized. «none» when nothing satisfies the conditions; «!late» when time ran out before knowing; another text that starts with "!" when the problem cannot be read. */
 public static String run(String problem,int most,int millis){try{Model model=new Model("banana");Map<String,IntVar> vars=new LinkedHashMap<String,IntVar>();IntVar goal=null;boolean max=false;
  for(String line:problem.split("\n")){String l=line.trim();if(l.isEmpty())continue;String kind=l.substring(0,l.indexOf(' ')),rest=l.substring(l.indexOf(' ')+1).trim();
   if(kind.equals("var")){String[] p=rest.split(" +");int low=Integer.parseInt(p[1]),high=Integer.parseInt(p[2]);if(low>high||(long)high-low>2000000||vars.size()>=400)return "!range";vars.put(p[0],model.intVar(p[0],low,high));}
   else if(kind.equals("con")){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(.+?)(<=|>=|!=|=|<|>)(.+)").matcher(rest);if(!m.matches())return "!relation";ArExpression a=new Reader(m.group(1),model,vars).all(),b=new Reader(m.group(3),model,vars).all();String r=m.group(2);(r.equals("=")?a.eq(b):r.equals("!=")?a.ne(b):r.equals("<")?a.lt(b):r.equals("<=")?a.le(b):r.equals(">")?a.gt(b):a.ge(b)).post();}
   else if(kind.equals("all")){String[] p=rest.split(",");IntVar[] v=new IntVar[p.length];for(int i=0;i<p.length;i++)v[i]=new Reader(p[i],model,vars).all().intVar();model.allDifferent(v).post();}
   else if(kind.equals("max")||kind.equals("min")){goal=new Reader(rest,model,vars).all().intVar();max=kind.equals("max");}
   else return "!line";}
  if(vars.isEmpty())return "!empty";Solver solver=model.getSolver();solver.limitTime(millis);IntVar[] all=vars.values().toArray(new IntVar[0]);StringBuilder out=new StringBuilder();
  if(goal!=null){model.setObjective(max,goal);String best=null,value=null;while(solver.solve()){StringBuilder line=new StringBuilder();for(IntVar v:all)line.append(line.length()>0?"\t":"").append(v.getName()).append('=').append(v.getValue());best=line.toString();value=String.valueOf(goal.getValue());}if(best==null)return solver.isStopCriterionMet()?"!late":"none";return (solver.isStopCriterionMet()?"good":"best")+"\ngoal="+value+"\n"+best;}
  int n=0;while(n<most&&solver.solve()){n++;StringBuilder line=new StringBuilder();for(IntVar v:all)line.append(line.length()>0?"\t":"").append(v.getName()).append('=').append(v.getValue());out.append(line).append('\n');}
  if(n==0)return solver.isStopCriterionMet()?"!late":"none";if(n==most&&solver.solve())out.append("more\n");else if(solver.isStopCriterionMet())out.append("more\n");return out.toString().trim();}catch(IllegalArgumentException e){return "!"+e.getMessage();}catch(Throwable e){return "!"+e;}}
}
