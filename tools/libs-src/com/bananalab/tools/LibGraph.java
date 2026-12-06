package com.bananalab.tools;
import java.util.*;
import org.jgrapht.Graph;
import org.jgrapht.GraphPath;
import org.jgrapht.alg.color.SaturationDegreeColoring;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.alg.cycle.CycleDetector;
import org.jgrapht.alg.flow.EdmondsKarpMFImpl;
import org.jgrapht.alg.interfaces.VertexColoringAlgorithm;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.alg.spanning.KruskalMinimumSpanningTree;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleDirectedWeightedGraph;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.jgrapht.traverse.TopologicalOrderIterator;
/** Own bridge to JGraphT (EPL-2.0 option of its dual licence): a network given as lines «from TAB to TAB weight», answers as lines of text. Classic algorithms, not a model. */
public final class LibGraph{
 /** op: path, tree, parts, order, colors, flow. A text that starts with "!" when it cannot be done: !node (unknown place), !none (no way), !cycle (the order goes round), !negative, !loop. */
 public static String run(String op,boolean directed,String edges,String from,String to){try{
  Graph<String,DefaultWeightedEdge> g=directed?new SimpleDirectedWeightedGraph<String,DefaultWeightedEdge>(DefaultWeightedEdge.class):new SimpleWeightedGraph<String,DefaultWeightedEdge>(DefaultWeightedEdge.class);
  for(String line:edges.split("\n")){if(line.isEmpty())continue;String[] p=line.split("\t");double w=p.length>2?Double.parseDouble(p[2]):1;if(p[0].equals(p[1]))return "!loop";if(w<0)return "!negative";g.addVertex(p[0]);g.addVertex(p[1]);DefaultWeightedEdge old=g.getEdge(p[0],p[1]);if(old!=null){if(w<g.getEdgeWeight(old))g.setEdgeWeight(old,w);}else g.setEdgeWeight(g.addEdge(p[0],p[1]),w);}
  StringBuilder out=new StringBuilder();
  if(op.equals("path")){if(!g.containsVertex(from)||!g.containsVertex(to))return "!node";GraphPath<String,DefaultWeightedEdge> path=DijkstraShortestPath.findPathBetween(g,from,to);if(path==null)return "!none";out.append("weight=").append(path.getWeight()).append("\npath=");for(String v:path.getVertexList())out.append(v).append('\t');return out.toString().trim();}
  if(op.equals("tree")){if(directed)return "!directed";org.jgrapht.alg.interfaces.SpanningTreeAlgorithm.SpanningTree<DefaultWeightedEdge> tree=new KruskalMinimumSpanningTree<String,DefaultWeightedEdge>(g).getSpanningTree();out.append("weight=").append(tree.getWeight()).append("\nparts=").append(new ConnectivityInspector<String,DefaultWeightedEdge>(g).connectedSets().size());List<String> lines=new ArrayList<String>();for(DefaultWeightedEdge e:tree.getEdges())lines.add(g.getEdgeSource(e)+"\t"+g.getEdgeTarget(e)+"\t"+g.getEdgeWeight(e));Collections.sort(lines);for(String l:lines)out.append("\nedge=").append(l);return out.toString();}
  if(op.equals("parts")){List<Set<String>> sets=new ConnectivityInspector<String,DefaultWeightedEdge>(g).connectedSets();out.append("parts=").append(sets.size());for(Set<String> s:sets){List<String> names=new ArrayList<String>(s);Collections.sort(names);out.append("\npart=");for(String v:names)out.append(v).append('\t');}return out.toString().trim();}
  if(op.equals("order")){if(!directed)return "!undirected";CycleDetector<String,DefaultWeightedEdge> c=new CycleDetector<String,DefaultWeightedEdge>(g);if(c.detectCycles()){List<String> names=new ArrayList<String>(c.findCycles());Collections.sort(names);out.append("!cycle");for(String v:names)out.append('\t').append(v);return out.toString();}out.append("order=");Iterator<String> it=new TopologicalOrderIterator<String,DefaultWeightedEdge>(g);while(it.hasNext())out.append(it.next()).append('\t');return out.toString().trim();}
  if(op.equals("colors")){if(directed)return "!directed";VertexColoringAlgorithm.Coloring<String> c=new SaturationDegreeColoring<String,DefaultWeightedEdge>(g).getColoring();out.append("colors=").append(c.getNumberColors());List<String> names=new ArrayList<String>(c.getColors().keySet());Collections.sort(names);for(String v:names)out.append("\ncolor=").append(v).append('\t').append(c.getColors().get(v));return out.toString();}
  if(op.equals("flow")){if(!directed)return "!undirected";if(!g.containsVertex(from)||!g.containsVertex(to)||from.equals(to))return "!node";EdmondsKarpMFImpl<String,DefaultWeightedEdge> f=new EdmondsKarpMFImpl<String,DefaultWeightedEdge>(g);out.append("flow=").append(f.calculateMaximumFlow(from,to));List<String> lines=new ArrayList<String>();for(Map.Entry<DefaultWeightedEdge,Double> e:f.getFlowMap().entrySet())if(e.getValue()>0)lines.add(g.getEdgeSource(e.getKey())+"\t"+g.getEdgeTarget(e.getKey())+"\t"+e.getValue());Collections.sort(lines);for(String l:lines)out.append("\nedge=").append(l);return out.toString();}
  return "!op";}catch(Throwable e){return "!"+e;}}
}
