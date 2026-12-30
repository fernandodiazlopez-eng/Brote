const formatExample = JSON.stringify({
  version: 1,
  routines: [
    {
      category: 'Fuerza',
      title: 'Fuerza en casa',
      durationMin: 20,
      exercises: [
        { name: 'Flexiones en la pared', setsReps: '2 × 8', isDropset: false, muscleGroups: ['pecho', 'triceps'] },
      ],
    },
    { category: 'Cardio', title: 'Paseo', durationMin: 20, exercises: [] },
  ],
}, null, 2);

export const ROUTINE_PROMPT = {
  es: `Ayúdame a preparar una semana de entrenamiento sencilla que pueda guardar en Upgrade.

Pregúntame todo junto y espera mi respuesta. Si ya tienes un dato, no lo vuelvas a preguntar. Puedo responder «no sé» o saltarme lo opcional.
1. ¿Qué quieres conseguir? Por ejemplo, ganar músculo, ganar fuerza, perder peso, mejorar el fondo o entrenar con constancia.
2. ¿Cuántos días puedes entrenar y cuánto tiempo tienes aproximadamente cada día?
3. ¿Dónde entrenas y qué material tienes a mano? Si tienes pesas, dime cuáles tienes o qué peso ya usas.
4. ¿Empiezas desde cero o ya entrenas? ¿Qué te gusta hacer y qué quieres evitar? Puedes mencionar cualquier limitación que quieras que tenga en cuenta.
5. Si quieres, ¿qué edad, altura y peso tienes? Es opcional.

Cuando te conteste, prepara una sola propuesta semanal. Usa ejercicios que pueda hacer con mi tiempo y material, contando también los descansos. Si repito la misma rutina varios días, inclúyela una sola vez. Si te falta algo imprescindible, haz una sola pregunta breve.

Dime en una línea qué rutina puedo hacer cada día. Después devuelve un único bloque JSON válido, siguiendo el ejemplo de formato de abajo. Sustituye el ejemplo por mis rutinas. Usa "version": 1 y conserva los nombres de las claves. No pongas comentarios ni comas al final dentro del JSON.

Por cada rutina, usa category ("Fuerza", "Híbrida" o "Cardio", exactamente así), title (nombre), durationMin (minutos aproximados, un entero de 1 a 240) y exercises (lista). Usa nombres claros y cortos.
- Fuerza o Híbrida: cada ejercicio lleva name y setsReps (series y repeticiones, por ejemplo "3 × 10", o un tiempo). Pon weightKg solo si he indicado una carga adecuada que ya utilizo. Omite weightKg si no tengo un peso que introducir. isDropset queda en false por defecto. Un dropset consiste en bajar el peso y seguir la misma serie con poco o ningún descanso. Solo márcalo si lo he pedido y encaja con mi experiencia. En muscleGroups puedes indicar varios de estos valores exactos: pecho, hombro, biceps, triceps, antebrazo, abdomen, espalda, gluteo, muslo, gemelos.
- Cardio: durationMin es el tiempo objetivo. distanceKm es opcional, solo si hemos definido una distancia. Deja exercises vacío para una actividad continua. Si hay tramos, cada uno lleva name y, si corresponde, durationMin y distanceKm.

Después del bloque dime: «Copia el código y pégalo en Upgrade → Rutinas → Nueva → Crear con código».

A continuación, fuera del bloque JSON, añade una sección «Cómo hacer los ejercicios». Sigue el orden de las rutinas y explica cada ejercicio distinto una sola vez. Usa el mismo nombre que en el código y una o dos frases sencillas: cómo colocarse al empezar y cómo hacer el movimiento. Si puedes consultar Internet, incluye una imagen que muestre ese ejercicio, con un enlace a la página original. Si no puedes mostrar la imagen, enlaza una demostración ilustrada o en vídeo que hayas comprobado y que corresponda a la variante propuesta. Si no puedes verificar una referencia, da solo la explicación escrita.

Ejemplo de formato:
${formatExample}`,
  en: `Help me plan a simple week of workouts that I can save in Upgrade.

Ask these questions together, then wait for my answers. Skip anything I've already told you. I can say “I don't know” or skip optional questions.
1. What's your goal? For example, build muscle, get stronger, lose weight, improve endurance, or exercise consistently.
2. How many days can you train, and how much time do you have each day?
3. Where do you train and what equipment is available? If you use weights, which ones do you already use?
4. Are you starting from scratch or already training? What do you enjoy and what would you like to avoid? Mention any limitations you want me to consider.
5. If you like, what are your age, height, and weight? This is optional.

After I answer, suggest one achievable week based on my time and equipment, including rest. If I repeat a routine on multiple days, include it only once. If essential information is missing, ask one short follow-up.

Use one line to suggest which routines to do on which days. Then return one valid JSON code block using the format below. Replace the sample routines with mine. Keep "version": 1 and the same field names. No comments or trailing commas inside the JSON.

Each routine has category (exactly "Fuerza", "Híbrida" or "Cardio"), title, durationMin (an integer from 1 to 240), and exercises. Keep names short and use my language.
- Strength or mixed: each exercise has name and setsReps (e.g. "3 × 10", or a time). Include weightKg only for a suitable load I told you I already use. isDropset defaults to false. A drop set means reducing the load and continuing the set with little or no rest. Use one only if I requested it and it fits my experience. In muscleGroups, use any of these exact IDs: pecho, hombro, biceps, triceps, antebrazo, abdomen, espalda, gluteo, muslo, gemelos.
- Cardio: durationMin is the target time. Include distanceKm only if we set a distance. Leave exercises empty for a continuous activity. If there are stages, give each a name and, where applicable, durationMin and distanceKm.

After the code block, say: “Copy the code and paste it into Upgrade → Routines → New → Create with code.”

Next, outside the JSON block, add a “How to do the exercises” section. Follow the routine order and explain each distinct exercise once. Use the same name as in the code and one or two plain-language sentences covering the starting position and the movement. If you can browse, include an image of the exercise and link to its original page. If you cannot show the image, link to a verified illustrated or video demonstration of the suggested variation. If you cannot verify a reference, use the written explanation alone.

Example format:
${formatExample}`,
};
