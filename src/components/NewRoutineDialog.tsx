import React, { useEffect, useRef, useState } from 'react';
import { ArrowLeft, ChevronRight, CircleHelp, Clipboard, Code, Plus, X } from 'lucide-react';
import { ROUTINE_PROMPT } from '../data/routinePrompt';
import { useI18n } from '../i18n/I18nContext';
import { parseRoutineCode, type RoutineFromCode } from '../utils/routineCode';

interface NewRoutineDialogProps {
  onClose: () => void;
  onCreateFromScratch: () => void;
  onImport: (routines: RoutineFromCode[]) => void;
}

const TEXT = {
  es: {
    manual: 'Crear desde cero',
    import: 'Crear con código',
    help: '¿No sabes cómo crear tus rutinas?',
    helpBody: 'Copia este prompt y pégalo en la IA que uses. Te hará unas preguntas sobre tus objetivos, tu tiempo y el material que tienes. Después te dará un código. Cópialo y pégalo en «Crear con código» para revisar tus rutinas y guardarlas en Upgrade.',
    copy: 'Copiar prompt',
    copied: 'Prompt copiado.',
    manualCopy: 'Selecciona y copia el prompt.',
    code: 'Código de las rutinas',
    paste: 'Pega aquí el código que te ha dado la IA.',
    review: 'Revisar rutinas',
    preview: 'Rutinas que se crearán',
    save: 'Crear rutinas',
    badJson: 'No se pudo leer el código. Copia el bloque completo que te dio la IA y vuelve a pegarlo.',
    badField: 'Este campo del código no es válido',
    fixField: 'Pídele a la IA que lo corrija siguiendo el prompt.',
  },
  en: {
    manual: 'Create from scratch',
    import: 'Create with code',
    help: 'Not sure how to create a routine?',
    helpBody: 'Copy this prompt and paste it into the AI app you use. It will ask about your goals, time, and equipment, then give you a code. Copy and paste that code into “Create with code” to review your routines and save them in Upgrade.',
    copy: 'Copy prompt',
    copied: 'Prompt copied.',
    manualCopy: 'Select and copy the prompt.',
    code: 'Routine code',
    paste: 'Paste the code from your AI app here.',
    review: 'Review routines',
    preview: 'Routines to create',
    save: 'Create routines',
    badJson: 'The code could not be read. Copy the full block from your AI app and paste it again.',
    badField: 'This field in the code is invalid',
    fixField: 'Ask the AI to fix it using the prompt.',
  },
};

export function NewRoutineDialog({ onClose, onCreateFromScratch, onImport }: NewRoutineDialogProps) {
  const { language, locale, t, formatCategory } = useI18n();
  const text = TEXT[language];
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [view, setView] = useState<'options' | 'help' | 'code'>('options');
  const [copyStatus, setCopyStatus] = useState<'copied' | 'unavailable' | null>(null);
  const [code, setCode] = useState('');
  const [preview, setPreview] = useState<RoutineFromCode[] | null>(null);
  const [error, setError] = useState('');
  const prompt = ROUTINE_PROMPT[language];

  useEffect(() => {
    const dialog = dialogRef.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, []);

  async function copyPrompt() {
    try {
      await navigator.clipboard.writeText(prompt);
      setCopyStatus('copied');
    } catch {
      // Some WebViews and HTTP origins only support copying a selection.
      const field = document.createElement('textarea');
      field.value = prompt;
      field.style.position = 'fixed';
      field.style.opacity = '0';
      field.readOnly = true;
      dialogRef.current?.append(field);
      try {
        field.select();
        setCopyStatus(document.execCommand('copy') ? 'copied' : 'unavailable');
      } catch {
        setCopyStatus('unavailable');
      } finally {
        field.remove();
      }
    }
  }

  function reviewCode(event: React.FormEvent) {
    event.preventDefault();
    try {
      setPreview(parseRoutineCode(code));
      setError('');
    } catch (reason) {
      const field = reason instanceof Error ? reason.message : 'JSON';
      setError(field === 'JSON' ? text.badJson : `${text.badField} (${field}). ${text.fixField}`);
      setPreview(null);
    }
  }

  const title = view === 'options' ? t.editor_new_routine : view === 'help' ? text.help : text.import;

  return (
    <dialog
      ref={dialogRef}
      aria-labelledby="new-routine-title"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
      className="fixed inset-0 m-auto w-[min(90vw,30rem)] max-w-full bg-transparent p-0 text-fg backdrop:bg-black/75 backdrop:backdrop-blur-sm"
    >
      <div className="modal-sheet sheet-panel max-h-[85dvh] space-y-4 overflow-y-auto p-5 sm:p-6">
        <div className="flex items-center gap-2 border-b border-subtle pb-3">
          {view !== 'options' && (
            <button type="button" aria-label={t.common_back} className="btn-quiet p-2" onClick={() => setView('options')}>
              <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            </button>
          )}
          <h3 id="new-routine-title" className="flex-1 text-base font-bold text-fg">{title}</h3>
          <button type="button" aria-label={t.common_close} className="btn-quiet p-2.5" onClick={onClose}>
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        {view === 'options' && (
          <div className="space-y-2.5">
            <button type="button" className="btn-secondary flex min-h-12 w-full items-center gap-3 px-3 text-left text-sm" onClick={onCreateFromScratch}>
              <Plus className="h-4 w-4" aria-hidden="true" />
              <span className="flex-1">{text.manual}</span>
              <ChevronRight className="h-4 w-4 text-fg-muted" aria-hidden="true" />
            </button>
            <button type="button" className="btn-secondary flex min-h-12 w-full items-center gap-3 px-3 text-left text-sm" onClick={() => setView('code')}>
              <Code className="h-4 w-4" aria-hidden="true" />
              <span className="flex-1">{text.import}</span>
              <ChevronRight className="h-4 w-4 text-fg-muted" aria-hidden="true" />
            </button>
            <button type="button" className="flex min-h-10 cursor-pointer items-center gap-2 rounded-sm text-left text-sm font-medium text-accent hover:underline focus-visible:outline focus-visible:outline-accent" onClick={() => setView('help')}>
              <CircleHelp className="h-4 w-4 shrink-0" aria-hidden="true" />
              {text.help}
            </button>
          </div>
        )}

        {view === 'help' && (
          <div className="space-y-3">
            <p className="text-sm leading-relaxed text-fg-secondary">{text.helpBody}</p>
            <button type="button" className="btn-primary flex min-h-11 w-full items-center justify-center gap-2 px-4 text-sm" onClick={() => void copyPrompt()}>
              <Clipboard className="h-4 w-4" aria-hidden="true" />
              {text.copy}
            </button>
            {copyStatus && (
              <p role="status" className="text-xs text-fg-secondary">
                {copyStatus === 'copied' ? text.copied : text.manualCopy}
              </p>
            )}
            {copyStatus === 'unavailable' && (
              <textarea aria-label={text.copy} readOnly value={prompt} rows={5} className="input-field w-full p-2 text-xs" />
            )}
          </div>
        )}

        {view === 'code' && (
          <form onSubmit={reviewCode} className="space-y-3">
            <label htmlFor="routine-import-code" className="block text-sm font-semibold">{text.code}</label>
            <textarea
              id="routine-import-code"
              rows={4}
              value={code}
              placeholder={text.paste}
              spellCheck={false}
              autoCapitalize="off"
              onChange={(event) => {
                setCode(event.target.value);
                setPreview(null);
                setError('');
              }}
              className="input-field w-full resize-y p-3 font-mono text-sm"
            />
            {error && <p role="alert" className="break-words text-sm text-fg-secondary">{error}</p>}
            {preview ? (
              <>
                <h4 className="text-sm font-bold">{text.preview} ({preview.length})</h4>
                <ul className="divide-y divide-subtle border-y border-subtle">
                  {preview.map((routine, index) => (
                    <li key={index} className="space-y-1 py-2">
                      <p className="break-words text-sm font-semibold">{routine.title}</p>
                      <p className="text-xs text-fg-muted">
                        {formatCategory(routine.category)} · {routine.durationMin} min
                        {routine.distanceKm !== undefined && ` · ${routine.distanceKm.toLocaleString(locale)} km`}
                      </p>
                      {routine.exercises.length > 0 && (
                        <ul className="space-y-0.5">
                          {routine.exercises.map((exercise, exerciseIndex) => (
                            <li key={exerciseIndex} className="break-words text-xs text-fg-secondary">
                              {exercise.name}
                              {exercise.setsReps && ` · ${exercise.setsReps}`}
                              {exercise.weightKg !== undefined && ` · ${exercise.weightKg.toLocaleString(locale)} kg`}
                              {exercise.durationMin !== undefined && ` · ${exercise.durationMin.toLocaleString(locale)} min`}
                              {exercise.distanceKm !== undefined && ` · ${exercise.distanceKm.toLocaleString(locale)} km`}
                            </li>
                          ))}
                        </ul>
                      )}
                    </li>
                  ))}
                </ul>
                <button type="button" className="btn-primary min-h-11 w-full px-4 text-sm" onClick={() => onImport(preview)}>
                  {text.save}
                </button>
              </>
            ) : (
              <button type="submit" disabled={!code.trim()} className="btn-primary min-h-11 w-full px-4 text-sm disabled:opacity-45">
                {text.review}
              </button>
            )}
          </form>
        )}
      </div>
    </dialog>
  );
}
