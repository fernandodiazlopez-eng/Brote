import type { Routine, RoutineExercise } from '../types';
import { isValidMuscleGroupId, sanitizeMuscleGroups } from './muscleRecovery';

export type RoutineFromCode = Omit<Routine, 'id' | 'xpReward' | 'exercises'> & {
  exercises: Omit<RoutineExercise, 'id'>[];
};

function invalid(field: string): never {
  throw new Error(field);
}

function record(value: unknown, field: string): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) invalid(field);
  return value as Record<string, unknown>;
}

function name(value: unknown, field: string): string {
  if (typeof value !== 'string' || value.trim() === '' || value.trim().length > 120) invalid(field);
  return value.trim();
}

function optionalNumber(value: unknown, min: number, max: number, field: string) {
  if (value === undefined || value === null) return undefined;
  if (typeof value !== 'number' || !Number.isFinite(value) || value < min || value > max) invalid(field);
  return Math.round(value * 100) / 100;
}

export function parseRoutineCode(code: string): RoutineFromCode[] {
  const trimmed = code.trim();
  const blocks = [...trimmed.matchAll(/^```(?:json)?[ \t]*\r?\n([\s\S]*?)^\s*```[ \t]*$/gim)];
  const payload = blocks.length === 1 ? blocks[0][1] : trimmed;
  let parsed: unknown;
  try {
    parsed = JSON.parse(payload);
  } catch {
    return invalid('JSON');
  }
  const data = record(parsed, 'JSON');
  if (data.version !== 1) invalid('version');
  if (!Array.isArray(data.routines) || data.routines.length === 0) invalid('routines');

  return data.routines.map((item, index) => {
    const path = `routines[${index + 1}]`;
    const routine = record(item, path);
    const { category, durationMin } = routine;
    if (category !== 'Fuerza' && category !== 'Híbrida' && category !== 'Cardio') {
      invalid(`${path}.category`);
    }
    if (
      typeof durationMin !== 'number' || !Number.isInteger(durationMin) ||
      durationMin < 1 || durationMin > 240
    ) {
      invalid(`${path}.durationMin`);
    }
    if (!Array.isArray(routine.exercises) || (category !== 'Cardio' && routine.exercises.length === 0)) {
      invalid(`${path}.exercises`);
    }
    const title = name(routine.title, `${path}.title`);
    const exercises = routine.exercises.map((item, exerciseIndex): RoutineFromCode['exercises'][number] => {
      const field = `${path}.exercises[${exerciseIndex + 1}]`;
      const exercise = record(item, field);
      const exerciseName = name(exercise.name, `${field}.name`);

      if (category === 'Cardio') {
        return {
          name: exerciseName,
          setsReps: '',
          durationMin: optionalNumber(exercise.durationMin, 0.5, 600, `${field}.durationMin`),
          distanceKm: optionalNumber(exercise.distanceKm, 0.01, 999, `${field}.distanceKm`),
        };
      }

      const setsReps = exercise.setsReps ?? '';
      if (typeof setsReps !== 'string' || setsReps.trim().length > 60) invalid(`${field}.setsReps`);
      const muscles = exercise.muscleGroups ?? [];
      if (!Array.isArray(muscles) || !muscles.every(isValidMuscleGroupId)) invalid(`${field}.muscleGroups`);
      if (exercise.isDropset != null && typeof exercise.isDropset !== 'boolean') invalid(`${field}.isDropset`);
      return {
        name: exerciseName,
        setsReps: setsReps.trim(),
        weightKg: optionalNumber(exercise.weightKg, 0.1, 2000, `${field}.weightKg`),
        isDropset: exercise.isDropset === true || undefined,
        muscleGroups: sanitizeMuscleGroups(muscles),
      };
    });

    const stagesDistance = exercises.reduce((sum, exercise) => sum + (exercise.distanceKm ?? 0), 0);
    const distanceKm = category === 'Cardio'
      ? optionalNumber(routine.distanceKm, 0.01, 999, `${path}.distanceKm`) ??
        (stagesDistance > 0 ? optionalNumber(stagesDistance, 0.01, 999, `${path}.distanceKm`) : undefined)
      : undefined;
    return { title, category, durationMin, distanceKm, exercises };
  });
}
