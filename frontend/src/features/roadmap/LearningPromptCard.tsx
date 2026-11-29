import { useState } from 'react'
import { Check, Copy, Sparkles, X } from 'lucide-react'
import type { LearningPromptResponse } from '@/types/api'
import { Button } from '@/components/ui/Button'

interface LearningPromptCardProps {
  promptData: LearningPromptResponse
  onClose: () => void
}

export function LearningPromptCard({ promptData, onClose }: LearningPromptCardProps) {
  const [copied, setCopied] = useState(false)

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(promptData.prompt)
      setCopied(true)
      setTimeout(() => setCopied(false), 2000)
    } catch {
      // Fallback for restricted clipboard contexts
      setCopied(false)
    }
  }

  return (
    <div
      role="region"
      aria-label={`AI learning prompt for ${promptData.skillName}`}
      className="rounded-xl border border-primary/30 bg-primary/5 p-4 space-y-3"
    >
      <div className="flex items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2 text-sm font-semibold text-foreground">
            <Sparkles className="h-4 w-4 text-primary" />
            <span>Personalized AI Tutoring Prompt — {promptData.skillName}</span>
          </div>
          <p className="text-xs text-muted-foreground">{promptData.disclaimer}</p>
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close prompt"
          className="text-muted-foreground hover:text-foreground p-1 rounded-md"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <pre className="whitespace-pre-wrap text-xs font-mono bg-card border border-border rounded-lg p-3 text-foreground overflow-x-auto max-h-72 overflow-y-auto">
        {promptData.prompt}
      </pre>

      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-xs text-muted-foreground">
          Target: {promptData.roleName} · Required {promptData.requiredLevel}%
          {promptData.measuredScore !== null ? ` · Measured ${promptData.measuredScore}%` : ' · Unassessed'}
        </span>
        <Button size="sm" variant={copied ? 'secondary' : 'primary'} onClick={handleCopy}>
          {copied ? (
            <>
              <Check className="h-3.5 w-3.5" />
              Copied to clipboard
            </>
          ) : (
            <>
              <Copy className="h-3.5 w-3.5" />
              Copy Learning Prompt
            </>
          )}
        </Button>
      </div>
    </div>
  )
}

