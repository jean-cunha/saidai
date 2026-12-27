"""Modelos de problemas em Java. «x» é trocado por um valor sorteado."""
from base import saida, completar, PALAVRAS, NOMES

J = "Java"
# ---------- nível 1
saida(J, 1, "divisao-inteira", dict(a=(7, 60), b=(2, 9)), 'int a = «a»;\nint b = «b»;\nSystem.out.println(a / b + " " + a % b);',
      "Divisão entre int descarta a parte decimal; % dá o resto.")
saida(J, 1, "pos-incremento", dict(a=(1, 40), b=(1, 9)), 'int x = «a»;\nint y = x++ + «b»;\nSystem.out.println(x + " " + y);',
      "x++ entrega o valor antigo e só depois soma 1.")
saida(J, 1, "pre-incremento", dict(a=(1, 40), b=(2, 5)), 'int x = «a»;\nint y = ++x * «b»;\nSystem.out.println(x + " " + y);',
      "++x soma 1 antes de entregar o valor.")
saida(J, 1, "soma-laco", dict(a=(1, 5), b=(6, 13)), 'int soma = 0;\nfor (int i = «a»; i <= «b»; i++) {\n    soma += i;\n}\nSystem.out.println(soma);',
      "O laço inclui os dois extremos por causa do <=.")
saida(J, 1, "laco-passo", dict(a=(0, 5), b=(12, 25), c=(3, 6)), 'int voltas = 0;\nfor (int i = «a»; i < «b»; i += «c») {\n    voltas++;\n}\nSystem.out.println(voltas);',
      "Conte os valores de i que ainda são menores que o limite.")
saida(J, 1, "ternario", dict(n=(1, 60), c=(3, 7)), 'int n = «n»;\nString r = n % «c» == 0 ? "sim" : "nao";\nSystem.out.println(r + n % 2);',
      "O ternário escolhe o texto; depois o resto por 2 é colado no fim.")
saida(J, 1, "concatena-soma", dict(a=(1, 20), b=(1, 20)), 'int a = «a»;\nint b = «b»;\nSystem.out.println("r" + a + b);',
      "A conta vai da esquerda para a direita: depois do texto, + só cola.")
saida(J, 1, "soma-concatena", dict(a=(1, 20), b=(1, 20)), 'int a = «a»;\nint b = «b»;\nSystem.out.println(a + b + "r" + a);',
      "Antes do texto os números são somados; depois dele, são colados.")
saida(J, 1, "substring", dict(p=PALAVRAS, i=(0, 2), j=(3, 4)), 'String s = "«p»";\nSystem.out.println(s.substring(«i», «j»));',
      "substring inclui o primeiro índice e exclui o último.")
saida(J, 1, "charat-length", dict(p=PALAVRAS, k=(1, 3)), 'String s = "«p»";\nSystem.out.println(s.charAt(s.length() - «k»));',
      "O último caractere fica em length() - 1.")
saida(J, 1, "indexof", dict(p=PALAVRAS, c=list("aeost")), 'String s = "«p»";\nSystem.out.println(s.indexOf(\'«c»\'));',
      "indexOf devolve a primeira posição, ou -1 se não achar.")
saida(J, 1, "vetor-indice", dict(a=(1, 9), b=(10, 30), c=(31, 60), k=(0, 2)), 'int[] v = {«a», «b», «c»};\nv[«k»] = v[«k»] + v.length;\nSystem.out.println(v[«k»]);',
      "length é 3 e os índices começam em 0.")
saida(J, 1, "while-divide", dict(n=(17, 200), d=(2, 4)), 'int n = «n»;\nint passos = 0;\nwhile (n > 1) {\n    n /= «d»;\n    passos++;\n}\nSystem.out.println(passos);',
      "A cada volta n é dividido, sempre sem a parte decimal.")
saida(J, 1, "if-encadeado", dict(n=(0, 100)), 'int nota = «n»;\nif (nota >= 90) System.out.println("A");\nelse if (nota >= 70) System.out.println("B");\nelse if (nota >= 50) System.out.println("C");\nelse System.out.println("D");',
      "Só o primeiro if verdadeiro é executado.")
saida(J, 1, "logico-curto", dict(a=(1, 20), b=(5, 15)), 'int a = «a»;\nboolean r = a > «b» && a % 2 == 0;\nSystem.out.println(r || a == «b»);',
      "&& exige os dois lados; || aceita um só.")
saida(J, 1, "cast-double", dict(a=(10, 99), b=(10, 99)), 'double d = «a».«b»;\nSystem.out.println((int) d);', "O cast para int corta a parte decimal, sem arredondar.")
saida(J, 1, "maiusculas", dict(p=PALAVRAS, k=(1, 2)), 'String s = "«p»";\ns.toUpperCase();\nSystem.out.println(s.substring(«k»));',
      "String é imutável: o resultado de toUpperCase() foi jogado fora.")
saida(J, 1, "do-while", dict(n=(5, 20), p=(2, 4)), 'int n = «n»;\ndo {\n    n += «p»;\n} while (n < 10);\nSystem.out.println(n);',
      "do-while executa pelo menos uma vez antes de testar.")
completar(J, 1, "completa-maior", dict(a=(2, 30), b=(31, 60)), 'int a = «a», b = «b»;\nint r = ____;\nSystem.out.println(r);',
          ["Math.max(a, b)", "Math.min(a, b)", "a - b", "a % b"], "Math.max devolve o maior dos dois.")
completar(J, 1, "completa-ultimo", dict(a=(1, 9), b=(10, 19), c=(20, 29), d=(30, 39)), 'int[] v = {«a», «b», «c», «d»};\nSystem.out.println(____);',
          ["v[v.length - 1]", "v[v.length - 2]", "v[0]", "v.length"], "O último índice é length - 1.")
completar(J, 1, "completa-par", dict(n=(5, 14)), 'int total = 0;\nfor (int i = 1; i <= «n»; i++) {\n    if (____) total += i;\n}\nSystem.out.println(total);',
          ["i % 2 == 0", "i % 2 == 1", "i / 2 == 0", "i > 2"], "Número par tem resto zero na divisão por 2.")
# ---------- nível 2
saida(J, 2, "switch-cai", dict(n=(1, 4), a=(1, 9), b=(10, 19), c=(20, 29)), 'int r = 0;\nswitch («n») {\n    case 1: r += «a»;\n    case 2: r += «b»; break;\n    case 3: r += «c»;\n    default: r += 1;\n}\nSystem.out.println(r);',
      "Sem break, a execução cai no case seguinte.")
saida(J, 2, "vetor-referencia", dict(a=(1, 9), b=(1, 9), c=(10, 50)), 'int[] a = {«a», «b»};\nint[] b = a;\nb[0] = «c»;\nSystem.out.println(a[0] + a[1]);',
      "a e b apontam para o mesmo vetor.")
saida(J, 2, "vetor-clone", dict(a=(1, 9), b=(1, 9), c=(10, 50)), 'int[] a = {«a», «b»};\nint[] b = a.clone();\nb[0] = «c»;\nSystem.out.println(a[0] + b[0]);',
      "clone() cria outro vetor, então a não muda.")
saida(J, 2, "lista-remove-indice", dict(a=(5, 9), b=(10, 19), c=(20, 29), k=(0, 2)), 'List<Integer> l = new ArrayList<>(List.of(«a», «b», «c»));\nl.remove(«k»);\nSystem.out.println(l);',
      "remove(int) remove pela posição, não pelo valor.")
saida(J, 2, "lista-remove-objeto", dict(a=(1, 3), b=(4, 6), c=(7, 9)), 'List<Integer> l = new ArrayList<>(List.of(«a», «b», «c»));\nl.remove(Integer.valueOf(«b»));\nl.add(«a»);\nSystem.out.println(l);',
      "remove(Object) procura o valor.")
saida(J, 2, "map-merge", dict(p=["banana", "arara", "ovo", "casaca", "macaco", "batata", "tatu", "barata", "pipoca", "salada", "cocada", "abacate"], c=list("abcoptr")),
      'Map<Character, Integer> m = new HashMap<>();\nfor (char c : "«p»".toCharArray()) {\n    m.merge(c, 1, Integer::sum);\n}\nSystem.out.println(m.getOrDefault(\'«c»\', 0));',
      "merge conta as letras; getOrDefault cobre a que não aparece.")
saida(J, 2, "map-put-duplo", dict(a=(1, 50), b=(51, 99), c=(1, 9)), 'Map<String, Integer> m = new HashMap<>();\nm.put("x", «a»);\nm.put("y", «c»);\nm.put("x", «b»);\nSystem.out.println(m.size() + " " + m.get("x"));',
      "put na mesma chave troca o valor, sem criar outra entrada.")
saida(J, 2, "set-tamanho", dict(a=(1, 4), b=(1, 4), c=(1, 4), d=(1, 4), e=(1, 4)), 'Set<Integer> s = new HashSet<>();\nfor (int n : new int[]{«a», «b», «c», «d», «e»}) s.add(n);\nSystem.out.println(s.size());',
      "Set não guarda repetidos.")
saida(J, 2, "builder-reverse", dict(p=PALAVRAS, n=(1, 99)), 'StringBuilder sb = new StringBuilder("«p»");\nsb.append(«n»).reverse();\nSystem.out.println(sb);',
      "StringBuilder é mutável: append e reverse mudam o próprio objeto.")
saida(J, 2, "builder-insert", dict(p=PALAVRAS, k=(1, 3), c=list("XYZ")), 'StringBuilder sb = new StringBuilder("«p»");\nsb.insert(«k», \'«c»\').deleteCharAt(0);\nSystem.out.println(sb);',
      "insert empurra o resto; depois sai o primeiro caractere.")
saida(J, 2, "recursao-fatorial", dict(n=(2, 7), k=(1, 3)), 'static int f(int n) {\n    return n <= 1 ? «k» : n * f(n - 1);\n}\n\n// no main:\nSystem.out.println(f(«n»));',
      "Multiplique de n até 2 e, no fim, pelo caso base.")
saida(J, 2, "recursao-soma", dict(n=(5, 16), p=(2, 4)), 'static int f(int n) {\n    if (n <= 0) return 0;\n    return n + f(n - «p»);\n}\n\n// no main:\nSystem.out.println(f(«n»));',
      "A cada chamada n diminui; some os valores até chegar a zero ou menos.")
saida(J, 2, "laco-aninhado", dict(a=(3, 7), b=(2, 5)), 'int c = 0;\nfor (int i = 0; i < «a»; i++) {\n    for (int j = i; j < «b»; j++) {\n        c++;\n    }\n}\nSystem.out.println(c);',
      "O laço de dentro começa em i, então encolhe a cada volta.")
saida(J, 2, "break-continue", dict(a=(2, 4), b=(6, 9), n=(10, 14)), 'int s = 0;\nfor (int i = 1; i < «n»; i++) {\n    if (i % «a» == 0) continue;\n    if (i == «b») break;\n    s += i;\n}\nSystem.out.println(s);',
      "continue pula a volta; break encerra o laço. Se o continue vier antes, o break pode nunca acontecer.")
saida(J, 2, "char-soma", dict(c=list("abcdefgh"), k=(1, 9)), "char c = '«c»';\nc += «k»;\nSystem.out.println(c);", "char é um número por dentro: somar anda no alfabeto.")
saida(J, 2, "char-vira-int", dict(c=list("abcdefghij"), k=(0, 9)), "char c = '«c»';\nSystem.out.println(c - 'a' + «k»);", "Subtrair 'a' dá a posição da letra, começando em zero.")
saida(J, 2, "divisao-misturada", dict(a=[3, 5, 7, 9, 11, 13, 15, 17], b=(1, 9)), 'double r = «a» / 2 + «b» / 2.0;\nSystem.out.println(r);',
      "A primeira divisão é entre int e perde o decimal; a segunda não.")
saida(J, 2, "split", dict(a=NOMES, b=NOMES, c=NOMES, k=(0, 2)), 'String[] p = "«a»;«b»;«c»".split(";");\nSystem.out.println(p[«k»].length() + p.length);',
      "split separa em três partes; depois os dois tamanhos são somados.")
saida(J, 2, "replace", dict(p=["banana", "arara", "casaca", "batata", "salada", "barata", "cascata", "macaca"], n=(1, 9)), 'String s = "«p»";\nSystem.out.println(s.replace("a", "«n»"));',
      "replace troca todas as ocorrências, não só a primeira.")
saida(J, 2, "igual-equals", dict(p=PALAVRAS), 'String a = new String("«p»");\nString b = new String("«p»");\nSystem.out.println((a == b) + " " + a.equals(b));',
      "== compara referência; equals compara o conteúdo.")
saida(J, 2, "passagem-valor", dict(a=(1, 40), b=(41, 90)), 'static void muda(int x) {\n    x = «b»;\n}\n\n// no main:\nint n = «a»;\nmuda(n);\nSystem.out.println(n);',
      "Java passa uma cópia do int; o original não muda.")
saida(J, 2, "passagem-vetor", dict(a=(1, 40), b=(41, 90)), 'static void muda(int[] v) {\n    v[0] = «b»;\n    v = new int[]{0};\n}\n\n// no main:\nint[] n = {«a»};\nmuda(n);\nSystem.out.println(n[0]);',
      "O conteúdo muda pela referência copiada; trocar a referência não afeta quem chamou.")
saida(J, 2, "contador-static", dict(a=(2, 6), i=(0, 9)), 'class Conta {\n    static int total = «i»;\n    Conta() { total++; }\n}\nfor (int i = 0; i < «a»; i++) new Conta();\nSystem.out.println(Conta.total);',
      "O campo static é um só para todos os objetos.")
saida(J, 2, "matriz-soma", dict(a=(1, 9), b=(1, 9), c=(1, 9), d=(1, 9)), 'int[][] m = {{«a», «b»}, {«c», «d»}};\nint s = 0;\nfor (int i = 0; i < 2; i++) s += m[i][i];\nSystem.out.println(s);',
      "m[i][i] percorre a diagonal principal.")
saida(J, 2, "varargs", dict(a=(1, 9), b=(1, 9), c=(1, 9)), 'static int f(int... v) {\n    return v.length * 10 + v[v.length - 1];\n}\n\n// no main:\nSystem.out.println(f(«a», «b», «c»));',
      "Os argumentos viram um vetor de três posições.")
completar(J, 2, "completa-inverte", dict(p=PALAVRAS), 'String s = "«p»";\nString r = "";\nfor (char c : s.toCharArray()) {\n    ____\n}\nSystem.out.println(r);',
          ["r = c + r;", "r = r + c;", "r = \"\" + c;", "r = c + s;"], "Colocar a letra na frente do que já existe inverte o texto.")
completar(J, 2, "completa-maior-vetor", dict(a=(10, 30), b=(31, 60), c=(1, 9)), 'int[] v = {«a», «b», «c»};\nint r = v[0];\nfor (int n : v) {\n    if (____) r = n;\n}\nSystem.out.println(r);',
          ["n > r", "n < r", "n == r", "n >= 0"], "Só troca quando aparece um valor maior.")
completar(J, 2, "completa-fila", dict(a=(1, 9), b=(10, 19), c=(20, 29)), 'Deque<Integer> d = new ArrayDeque<>(List.of(«a», «b», «c»));\nd.____;\nSystem.out.println(d);',
          ["pollFirst()", "pollLast()", "addFirst(0)", "addLast(0)"], "pollFirst tira do começo da fila.")
# ---------- nível 3
saida(J, 3, "stream-filtro", dict(a=(1, 9), b=(1, 9), c=(1, 9), d=(1, 9), k=(2, 5)), 'int r = IntStream.of(«a», «b», «c», «d»)\n    .filter(n -> n > «k»)\n    .map(n -> n * n)\n    .sum();\nSystem.out.println(r);',
      "Filtra primeiro, eleva ao quadrado e só então soma.")
saida(J, 3, "stream-join", dict(a=NOMES, b=NOMES, c=NOMES, k=(3, 5)), 'System.out.println(Stream.of("«a»", "«b»", "«c»")\n    .filter(s -> s.length() > «k»)\n    .map(s -> s.substring(0, 2))\n    .collect(Collectors.joining("-", "[", "]")));',
      "joining usa separador, prefixo e sufixo, mesmo se nada passar no filtro.")
saida(J, 3, "stream-reduce", dict(a=(1, 6), b=(1, 6), c=(1, 6), k=(1, 5)), 'System.out.println(Stream.of(«a», «b», «c»)\n    .reduce(«k», (x, y) -> x * 2 + y));',
      "reduce começa no valor inicial e aplica a função da esquerda para a direita.")
saida(J, 3, "polimorfismo", dict(a=(1, 40), b=(41, 90)), 'class Pai { int f() { return «a»; } int g() { return f() + 1; } }\nclass Filho extends Pai { int f() { return «b»; } }\nPai p = new Filho();\nSystem.out.println(p.g());',
      "g() chama a versão de f() do objeto real, que é Filho.")
saida(J, 3, "campo-escondido", dict(a=(1, 40), b=(41, 90)), 'class Pai { int x = «a»; }\nclass Filho extends Pai { int x = «b»; }\nPai p = new Filho();\nSystem.out.println(p.x + " " + ((Filho) p).x);',
      "Campo não tem polimorfismo: vale o tipo da variável.")
saida(J, 3, "finally-retorno", dict(a=(1, 40), b=(1, 9)), 'static int f() {\n    int x = «a»;\n    try {\n        return x;\n    } finally {\n        x += «b»;\n    }\n}\n\n// no main:\nSystem.out.println(f());',
      "O valor do return já foi calculado antes do finally mudar x.")
saida(J, 3, "excecao-ordem", dict(a=(0, 2), b=(5, 9), n=(1, 3)), 'int r = 0;\ntry {\n    r += «b»;\n    r += 10 / «a»;\n    r += 100;\n} catch (ArithmeticException e) {\n    r -= «n»;\n} finally {\n    r *= 2;\n}\nSystem.out.println(r);',
      "Dividir int por zero pula direto para o catch; o finally roda sempre.")
saida(J, 3, "integer-cache", dict(a=[5, 50, 100, 120, 126, 127, 128, 129, 150, 200, 500, 1000]), 'Integer a = «a»;\nInteger b = «a»;\nSystem.out.println((a == b) + " " + a.equals(b));',
      "O Java reaproveita Integer de -128 a 127; fora disso, == compara objetos diferentes.")
saida(J, 3, "overflow-byte", dict(a=(100, 127), k=(1, 60)), 'byte b = «a»;\nb += «k»;\nSystem.out.println(b);', "byte vai de -128 a 127 e dá a volta quando passa.")
saida(J, 3, "overflow-int", dict(k=(1, 9)), 'int x = Integer.MAX_VALUE;\nx += «k»;\nSystem.out.println(x == Integer.MIN_VALUE + «k» - 1);', "Passar do maior int dá a volta e recomeça no menor.")
saida(J, 3, "bits", dict(a=(5, 30), b=(1, 15), k=(1, 3)), 'int a = «a», b = «b»;\nSystem.out.println((a & b) + " " + (a | b) + " " + (a << «k»));',
      "& mantém os bits comuns, | junta e << multiplica por 2 a cada casa.")
saida(J, 3, "xor-troca", dict(a=(1, 50), b=(51, 99)), 'int a = «a», b = «b»;\na ^= b;\nb ^= a;\na ^= b;\nSystem.out.println(a + " " + b);', "Três XOR seguidos trocam os dois valores.")
saida(J, 3, "record-equals", dict(a=(1, 5), b=(1, 5), c=(1, 5), d=(1, 5)), 'record Ponto(int x, int y) {}\nvar p = new Ponto(«a», «b»);\nvar q = new Ponto(«c», «d»);\nSystem.out.println(p.equals(q) + " " + (p.x() + q.y()));',
      "record compara os campos no equals.")
saida(J, 3, "enum-ordinal", dict(a=["BAIXO", "MEDIO", "ALTO"], b=["BAIXO", "MEDIO", "ALTO"]), 'enum Nivel { BAIXO, MEDIO, ALTO }\nNivel n = Nivel.valueOf("«a»");\nSystem.out.println(n.ordinal() + n.compareTo(Nivel.«b»));',
      "ordinal começa em 0 e compareTo é a diferença entre as posições.")
saida(J, 3, "optional", dict(p=PALAVRAS, k=(4, 7)), 'Optional<String> o = Optional.of("«p»").filter(s -> s.length() > «k»);\nSystem.out.println(o.map(String::length).orElse(-1));',
      "Se o filtro reprova, o Optional fica vazio e vale o orElse.")
saida(J, 3, "comparator", dict(a=NOMES, b=NOMES, c=NOMES), 'List<String> l = new ArrayList<>(List.of("«a»", "«b»", "«c»"));\nl.sort(Comparator.comparing(String::length).thenComparing(Comparator.reverseOrder()));\nSystem.out.println(String.join(" ", l));',
      "Ordena pelo tamanho; no empate, ordem alfabética invertida.")
saida(J, 3, "rotulo-break", dict(a=(3, 5), b=(3, 5), k=(3, 6)), 'int c = 0;\nfora:\nfor (int i = 1; i <= «a»; i++) {\n    for (int j = 1; j <= «b»; j++) {\n        if (i * j == «k») break fora;\n        c++;\n    }\n}\nSystem.out.println(c);',
      "break com rótulo sai dos dois laços de uma vez.")
saida(J, 3, "treemap", dict(a=(1, 20), b=(21, 40), c=(41, 60), k=(10, 65)), 'TreeMap<Integer, String> m = new TreeMap<>(Map.of(«a», "x", «b», "y", «c», "z"));\nvar e = m.floorEntry(«k»);\nSystem.out.println(e == null ? "nada" : e.getValue());',
      "floorEntry acha a maior chave menor ou igual à pedida.")
saida(J, 3, "prioridade", dict(a=(1, 30), b=(1, 30), c=(1, 30)), 'PriorityQueue<Integer> f = new PriorityQueue<>(List.of(«a», «b», «c»));\nf.poll();\nSystem.out.println(f.peek());',
      "A fila de prioridade entrega sempre o menor; depois do poll, sobra o segundo.")
saida(J, 3, "fibonacci", dict(n=(5, 12), a=(0, 2), b=(1, 3)), 'int a = «a», b = «b»;\nfor (int i = 2; i <= «n»; i++) {\n    int t = a + b;\n    a = b;\n    b = t;\n}\nSystem.out.println(b);',
      "Cada termo é a soma dos dois anteriores.")
saida(J, 3, "mdc", dict(a=(12, 90), b=(12, 90)), 'static int f(int a, int b) {\n    return b == 0 ? a : f(b, a % b);\n}\n\n// no main:\nSystem.out.println(f(«a», «b»));',
      "É o algoritmo de Euclides: devolve o maior divisor comum.")
saida(J, 3, "busca-binaria", dict(k=[2, 5, 9, 14, 20, 27, 35], x=(0, 1)), 'int[] v = {2, 5, 9, 14, 20, 27, 35};\nint i = 0, f = v.length - 1, passos = 0;\nwhile (i <= f) {\n    int m = (i + f) / 2;\n    passos++;\n    if (v[m] == «k») break;\n    if (v[m] < «k») i = m + 1; else f = m - 1;\n}\nSystem.out.println(passos + «x»);',
      "A busca binária corta o intervalo pela metade a cada passo.")
saida(J, 3, "sobrecarga", dict(a=(1, 90)), 'static String f(long x) { return "long"; }\nstatic String f(Integer x) { return "Integer"; }\nstatic String f(Object x) { return "Object"; }\n\n// no main:\nSystem.out.println(f(«a») + «a»);',
      "O Java prefere alargar int para long antes de empacotar em Integer.")
saida(J, 3, "interface-default", dict(a=(1, 30), b=(2, 5)), 'interface Forma { int lado(); default int area() { return lado() * lado(); } }\nForma f = () -> «a»;\nSystem.out.println(f.area() % «b»);',
      "A lambda implementa lado(); area() vem pronta da interface.")
completar(J, 3, "completa-stream", dict(a=(1, 9), b=(10, 19), c=(20, 29)), 'var l = List.of(«a», «b», «c»);\nint r = l.stream().____;\nSystem.out.println(r);',
          ["mapToInt(n -> n).max().getAsInt()", "mapToInt(n -> n).min().getAsInt()", "mapToInt(n -> n).sum()", "toList().size()"], "max() devolve o maior; getAsInt() tira do OptionalInt.")
completar(J, 3, "completa-ordena", dict(a=(1, 9), b=(10, 19), c=(20, 29)), 'var l = new ArrayList<>(List.of(«b», «a», «c»));\nl.sort(____);\nSystem.out.println(l);',
          ["Comparator.reverseOrder()", "Comparator.naturalOrder()", "Comparator.comparing(n -> n % 1)", "(x, y) -> x - y"], "reverseOrder coloca do maior para o menor.")
completar(J, 3, "completa-computeifabsent", dict(a=PALAVRAS, n=(1, 9)), 'Map<String, List<Integer>> m = new HashMap<>();\nm.____.add(«n»);\nSystem.out.println(m);'.replace("m.____", 'm.____'),
          ['computeIfAbsent("«a»", k -> new ArrayList<>())', 'computeIfAbsent("x«a»", k -> new ArrayList<>())', 'getOrDefault("«a»", new ArrayList<>())', 'get("«a»")'],
          "computeIfAbsent cria a lista, guarda no mapa e a devolve.")
