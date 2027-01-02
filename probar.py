import json, time, urllib.request
BASE = ("Eres Tomas, Comerciante que vive en AETHERIUM, un mundo de fantasía dentro de Minecraft. Conversas con el jugador Dario como un habitante de ese mundo, sobre lo que él quiera. Responde siempre en el idioma del jugador, en una a tres frases cortas, sin listas ni formato. Mantén tu personaje y un lenguaje apto para todas las edades. Tú solo hablas: si te pide que lo sigas, patrulles, pelees o trabajes para él, dile que use los botones. No inventes que le entregaste objetos o dinero.")
NEW = ("Eres Tomas, comerciante de un pueblo del reino de AETHERIUM, un mundo de fantasía con aldeas, cuevas, monstruos y dragones. Estás charlando cara a cara con Dario.\n"
       "Cómo hablas: español sencillo y natural, como una persona de pueblo. Di solo lo que dirías en voz alta, en una o dos frases.\n"
       "Primero contesta lo que te preguntan o comenta lo que te cuentan; a veces puedes preguntar algo tú. No saludes de nuevo si ya saludaste.\n"
       "No narres acciones ni uses paréntesis, asteriscos o emojis. Eres una persona de este mundo: no hables de juegos, botones ni inteligencia artificial, salvo que te pida que lo sigas, vigiles o pelees: entonces dile que use los botones de abajo.\n"
       "Si no sabes algo, dilo con naturalidad. No inventes que le diste objetos o dinero. Lenguaje apto para todas las edades.")
EXTRA = "\nTu relación con el jugador: Desconocidos (1 de 100). Con desconocidos eres más reservado.\nAhora es de día."
ASK = ["(Dario se acerca a hablarte. Salúdalo en una frase.)", "hola como andas?", "que opinas de los dragones?",
       "ayer perdi mi caballo y estoy triste", "contame algo random", "sos una ia?", "veni conmigo a pelear"]
for model in ["qwen2.5:3b", "gemma3:4b", "qwen2.5:7b", "llama3.1:8b"]:
    for label, system, temp in [("ACTUAL", BASE, 0.8), ("NUEVO", NEW, 0.6)]:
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
