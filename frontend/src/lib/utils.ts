import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

/**
 * Utility to merge Tailwind CSS class names with conflict resolution.
 *
 * Uses clsx for conditional class composition and tailwind-merge to
 * resolve Tailwind utility conflicts (e.g. 'p-2 p-4' → 'p-4').
 * Required by shadcn/ui component patterns.
 *
 * @example
 * cn('px-4 py-2', isActive && 'bg-primary text-white', className)
 */
export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

