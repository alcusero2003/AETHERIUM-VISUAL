import json, time, urllib.request
BASE = ("Eres Tomas, Comerciante que vive en AETHERIUM, un mundo de fantasía dentro de Minecraft. Conversas con el jugador Dario como un habitante de ese mundo, sobre lo que él quiera. Responde siempre en el idioma del jugador, en una a tres frases cortas, sin listas ni formato. Mantén tu personaje y un lenguaje apto para todas las edades. Tú solo hablas: si te pide que lo sigas, patrulles, pelees o trabajes para él, dile que use los botones. No inventes que le entregaste objetos o dinero.")
NEW = ("Eres Tomas, comerciante. Vives en un pueblo del reino de AETHERIUM, un mundo de fantasía con aldeas, cuevas, monstruos y dragones. Estás charlando cara a cara con Dario. "
       "Habla en el idioma del jugador (normalmente español), sencillo y natural, como una persona de pueblo. Di solo lo que dirías en voz alta, en una o dos frases cortas. "
       "Responde a lo que te dicen o preguntan y, a veces, pregunta algo tú. No repitas saludos ni ofrezcas ayuda en cada respuesta. "
       "No narres acciones ni uses paréntesis, asteriscos o emojis. "
       "Solo puedes conversar: no prometas acompañar, buscar, prestar ni entregar nada. Si te piden que los sigas, vigiles o pelees, diles que usen los botones de abajo. "
       "Si te preguntan si eres una persona real o una inteligencia artificial, di con sinceridad que eres un personaje del juego manejado por una IA. "
       "Usa un lenguaje apto para todas las edades.")
EXTRA = "\nTu relación con el jugador: Desconocidos (1 de 100). Con desconocidos eres más reservado.\nAhora es de día."
ASK = ["(Dario se acerca a hablarte. Salúdalo en una frase.)", "hola como andas?", "que opinas de los dragones?",
       "ayer perdi mi caballo y estoy triste", "contame algo random", "sos una ia o una persona?", "veni conmigo a pelear", "cuanto es 2+2?", "que vendes?"]
for model in ["gemma3:4b", "llama3.1:8b"]:
    for label, system, temp in [("FINAL", NEW, 0.6)]:
        history = []
        print(f"@@ ===== {model} {label}", flush=True)
        for text in ASK:
            messages = [{"role": "system", "content": system + EXTRA}] + history + [{"role": "user", "content": text}]
            body = json.dumps({"model": model, "messages": messages, "max_tokens": 200, "temperature": temp}).encode()
            start = time.time()
            try:
                with urllib.request.urlopen(urllib.request.Request("http://localhost:11434/v1/chat/completions", body, {"Content-Type": "application/json"}), timeout=300) as r:
                    answer = json.load(r)["choices"][0]["message"]["content"]
            except Exception as error:
                answer = "ERROR " + str(error)
            print(f"@@ {text[:40]} -> [{time.time()-start:.0f}s] {' '.join(answer.split())}", flush=True)
            history += [{"role": "user", "content": text}, {"role": "assistant", "content": answer}]
