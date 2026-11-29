import { useState, type KeyboardEvent } from 'react'
import { Plus, X } from 'lucide-react'
import { Input } from '@/components/ui/Input'
import { Button } from '@/components/ui/Button'
import { cn } from '@/lib/utils'

interface TagInputProps {
  id: string
  label: string
  helperText?: string
  placeholder: string
  values: string[]
  suggestions?: string[]
  maxItems: number
  error?: string
  onChange: (next: string[]) => void
}

/**
 * Accessible tag/chip input for structured string arrays
 * (interests and self-reported skills).
 */
export function TagInput({
  id,
  label,
  helperText,
  placeholder,
  values,
  suggestions = [],
  maxItems,
  error,
  onChange,
}: TagInputProps) {
  const [draft, setDraft] = useState('')

  function addTag(raw: string) {
    const trimmed = raw.trim()
    if (!trimmed) return
    if (values.length >= maxItems) return
    const exists = values.some((v) => v.toLowerCase() === trimmed.toLowerCase())
    if (!exists) {
      onChange([...values, trimmed])
    }
    setDraft('')
  }

  function removeTag(index: number) {
    onChange(values.filter((_, i) => i !== index))
  }

  function handleKeyDown(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault()
      addTag(draft)
    }
  }

  const remainingSuggestions = suggestions.filter(
    (s) => !values.some((v) => v.toLowerCase() === s.toLowerCase())
  )

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <label htmlFor={id} className="text-sm font-medium text-foreground">
          {label}
        </label>
        <span className="text-xs text-muted-foreground">
          {values.length}/{maxItems}
        </span>
      </div>

      {helperText && <p className="text-xs text-muted-foreground">{helperText}</p>}

      <div className="flex gap-2">
        <Input
          id={id}
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={placeholder}
          maxLength={100}
          disabled={values.length >= maxItems}
          error={Boolean(error)}
        />
        <Button
          type="button"
          variant="outline"
          onClick={() => addTag(draft)}
          disabled={!draft.trim() || values.length >= maxItems}
          aria-label={`Add ${label}`}
        >
          <Plus className="h-4 w-4" />
          Add
        </Button>
      </div>

      {values.length > 0 && (
        <div className="flex flex-wrap gap-1.5 pt-1">
          {values.map((item, idx) => (
            <span
              key={item}
              className={cn(
                'inline-flex items-center gap-1 rounded-md border border-primary/20 bg-primary/10',
                'px-2.5 py-1 text-xs font-medium text-primary'
              )}
            >
              {item}
              <button
                type="button"
                onClick={() => removeTag(idx)}
                aria-label={`Remove ${item}`}
                className="rounded-xs hover:bg-primary/20 p-0.5 cursor-pointer"
              >
                <X className="h-3 w-3" />
              </button>
            </span>
          ))}
        </div>
      )}

      {remainingSuggestions.length > 0 && values.length < maxItems && (
        <div className="flex flex-wrap items-center gap-1.5 pt-1">
          <span className="text-xs text-muted-foreground">Suggestions:</span>
          {remainingSuggestions.slice(0, 6).map((suggestion) => (
            <button
              key={suggestion}
              type="button"
              onClick={() => addTag(suggestion)}
              className="rounded-md border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground hover:text-foreground hover:bg-muted transition-colors cursor-pointer"
            >
              + {suggestion}
            </button>
          ))}
        </div>
      )}

      {error && <p className="text-xs text-destructive">{error}</p>}
    </div>
  )
}

