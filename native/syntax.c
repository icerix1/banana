// Banana: reads pasted Python, JavaScript or C with Tree-sitter 0.24.7 and its grammars (all MIT) and reports,
// as plain lines, where the syntax breaks and what the code defines. Nothing is executed.
//   N <lines> <named nodes>                                   always first
//   E <row> <column in characters> <start> <end> [missing]    a part that does not parse, or a missing token
//   D <row> <kind F|M|C|S|U|E> <depth> <name start> <name end> <params start> <params end>
//   I <row> <start> <end>                                     an import / include
// Rows and columns start at 1; start/end are byte offsets in the source that was passed in.
#ifndef BANANA_NO_JNI
#include <jni.h>
#endif
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "tree_sitter/api.h"
const TSLanguage* tree_sitter_python(void);
const TSLanguage* tree_sitter_javascript(void);
const TSLanguage* tree_sitter_c(void);
typedef struct { char* at; size_t used, room; int items, nodes; const char* src; int lang; } Out;
static void put(Out* o, const char* line) {
  size_t n = strlen(line);
  if (o->items >= 400 || o->used + n + 2 > o->room) return;
  memcpy(o->at + o->used, line, n); o->used += n; o->at[o->used++] = '\n'; o->items++;
}
static unsigned column(const char* src, TSNode n) {
  TSPoint p = ts_node_start_point(n); uint32_t b = ts_node_start_byte(n); unsigned c = 1;
  for (uint32_t i = b - p.column; i < b; i++) if ((src[i] & 0xC0) != 0x80) c++;
  return c;
}
static int is(TSNode n, const char* type) { return strcmp(ts_node_type(n), type) == 0; }
static TSNode field(TSNode n, const char* name) { return ts_node_child_by_field_name(n, name, (uint32_t)strlen(name)); }
static void define(Out* o, TSNode at, char kind, int depth, TSNode name, TSNode params) {
  char line[160];
  if (ts_node_is_null(name)) return;
  snprintf(line, sizeof line, "D\t%u\t%c\t%d\t%u\t%u\t%u\t%u", ts_node_start_point(at).row + 1, kind, depth, ts_node_start_byte(name), ts_node_end_byte(name),
           ts_node_is_null(params) ? 0 : ts_node_start_byte(params), ts_node_is_null(params) ? 0 : ts_node_end_byte(params));
  put(o, line);
}
// 0: nothing; 1: a function-like definition; 2: a class-like one (functions inside are methods).
static int definition(Out* o, TSNode n, int depth, int in_class) {
  const char* t = ts_node_type(n);
  TSNode none = field(n, "\x01");
  if (o->lang == 0) {
    if (!strcmp(t, "function_definition")) { define(o, n, in_class ? 'M' : 'F', depth, field(n, "name"), field(n, "parameters")); return 1; }
    if (!strcmp(t, "class_definition")) { define(o, n, 'C', depth, field(n, "name"), none); return 2; }
  } else if (o->lang == 1) {
    if (!strcmp(t, "function_declaration") || !strcmp(t, "generator_function_declaration")) { define(o, n, 'F', depth, field(n, "name"), field(n, "parameters")); return 1; }
    if (!strcmp(t, "method_definition")) { define(o, n, 'M', depth, field(n, "name"), field(n, "parameters")); return 1; }
    if (!strcmp(t, "class_declaration")) { define(o, n, 'C', depth, field(n, "name"), none); return 2; }
    if (!strcmp(t, "variable_declarator")) {
      TSNode v = field(n, "value");
      if (!ts_node_is_null(v) && (is(v, "arrow_function") || is(v, "function_expression"))) {
        TSNode p = field(v, "parameters"); if (ts_node_is_null(p)) p = field(v, "parameter");
        define(o, n, 'F', depth, field(n, "name"), p); return 1;
      }
    }
  } else {
    if (!strcmp(t, "function_definition")) {
      TSNode d = field(n, "declarator"), params = none;
      for (int i = 0; i < 12 && !ts_node_is_null(d) && !is(d, "identifier"); i++) {
        if (is(d, "function_declarator") && ts_node_is_null(params)) params = field(d, "parameters");
        d = field(d, "declarator");
      }
      define(o, n, 'F', depth, d, params); return 1;
    }
    if ((!strcmp(t, "struct_specifier") || !strcmp(t, "union_specifier") || !strcmp(t, "enum_specifier")) && !ts_node_is_null(field(n, "body"))) {
      define(o, n, t[0] == 's' ? 'S' : t[0] == 'u' ? 'U' : 'E', depth, field(n, "name"), none); return 0;
    }
  }
  return 0;
}
static void walk(Out* o, TSTreeCursor* c, int depth, int in_class, int level) {
  TSNode n = ts_tree_cursor_current_node(c);
  char line[160];
  if (ts_node_is_named(n)) o->nodes++;
  if (ts_node_is_missing(n)) {
    snprintf(line, sizeof line, "E\t%u\t%u\t%u\t%u\t%.40s", ts_node_start_point(n).row + 1, column(o->src, n), ts_node_start_byte(n), ts_node_end_byte(n), ts_node_type(n));
    put(o, line); return;
  }
  if (ts_node_is_error(n)) {
    snprintf(line, sizeof line, "E\t%u\t%u\t%u\t%u", ts_node_start_point(n).row + 1, column(o->src, n), ts_node_start_byte(n), ts_node_end_byte(n));
    put(o, line); return;
  }
  const char* t = ts_node_type(n);
  if ((o->lang == 0 && (!strcmp(t, "import_statement") || !strcmp(t, "import_from_statement"))) || (o->lang == 1 && !strcmp(t, "import_statement")) || (o->lang == 2 && !strcmp(t, "preproc_include"))) {
    snprintf(line, sizeof line, "I\t%u\t%u\t%u", ts_node_start_point(n).row + 1, ts_node_start_byte(n), ts_node_end_byte(n));
    put(o, line); return;
  }
  int made = definition(o, n, depth, in_class);
  if (level > 300 || !ts_tree_cursor_goto_first_child(c)) return;
  do walk(o, c, depth + (made ? 1 : 0), made == 2 ? 1 : made == 1 ? 0 : in_class, level + 1); while (ts_tree_cursor_goto_next_sibling(c));
  ts_tree_cursor_goto_parent(c);
}
// The report for one source; NULL when the language is unknown, the text is too long or memory ran out; "T" when the time limit was reached.
// The caller frees the result; *used receives its length.
char* banana_syntax(int lang, const char* text, size_t n, int ms, size_t* used) {
  if (!text || lang < 0 || lang > 2 || n == 0 || n > 400000) return NULL;
  char* src = (char*)malloc(n + 1);
  Out o; memset(&o, 0, sizeof o); o.room = 48000; o.at = (char*)malloc(o.room); o.src = src; o.lang = lang;
  TSParser* parser = ts_parser_new();
  int fine = 0;
  if (src && o.at && parser) {
    memcpy(src, text, n); src[n] = 0;
    ts_parser_set_language(parser, lang == 0 ? tree_sitter_python() : lang == 1 ? tree_sitter_javascript() : tree_sitter_c());
    ts_parser_set_timeout_micros(parser, (uint64_t)(ms < 50 ? 50 : ms > 20000 ? 20000 : ms) * 1000);
    TSTree* tree = ts_parser_parse_string_encoding(parser, NULL, src, (uint32_t)n, TSInputEncodingUTF8);
    if (!tree) { o.at[0] = 'T'; o.used = 1; }
    else {
      TSNode root = ts_tree_root_node(tree);
      char head[64]; o.used = 40; // room kept for the first line
      TSTreeCursor c = ts_tree_cursor_new(root);
      walk(&o, &c, 0, 0, 0);
      ts_tree_cursor_delete(&c);
      int k = snprintf(head, sizeof head, "N\t%u\t%d", ts_node_end_point(root).row + 1, o.nodes);
      memset(o.at, ' ', 40); memcpy(o.at, head, (size_t)k); o.at[39] = '\n';
      ts_tree_delete(tree);
    }
    fine = 1;
  }
  if (parser) ts_parser_delete(parser);
  free(src);
  if (!fine) { free(o.at); return NULL; }
  *used = o.used; return o.at;
}
#ifndef BANANA_NO_JNI
JNIEXPORT jbyteArray JNICALL Java_com_bananalab_lite_Syntax_read(JNIEnv* env, jclass type, jint lang, jbyteArray source, jint ms) {
  (void)type;
  if (!source) return NULL;
  jsize n = (*env)->GetArrayLength(env, source);
  if (n <= 0 || n > 400000) return NULL;
  char* src = (char*)malloc((size_t)n);
  if (!src) return NULL;
  (*env)->GetByteArrayRegion(env, source, 0, n, (jbyte*)src);
  size_t used = 0; char* out = banana_syntax(lang, src, (size_t)n, ms, &used);
  free(src);
  if (!out) return NULL;
  jbyteArray result = (*env)->NewByteArray(env, (jsize)used);
  if (result) (*env)->SetByteArrayRegion(env, result, 0, (jsize)used, (const jbyte*)out);
  free(out);
  return result;
}
#endif
