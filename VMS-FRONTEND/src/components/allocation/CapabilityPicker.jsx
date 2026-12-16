import { useId, useState } from 'react'

/**
 * Edits a list of skills or locations: suggestions come from master data, but any value can be typed.
 * Values are compared case-insensitively, so "java" and "Java" are one entry.
 */
export default function CapabilityPicker({ label, values, onChange, options = [], placeholder }) {
    const [draft, setDraft] = useState('')
    const listId = useId()
    const inputId = useId()

    const add = () => {
        const value = draft.trim()
        if (!value) return
        if (!values.some((v) => v.toLowerCase() === value.toLowerCase())) onChange([...values, value])
        setDraft('')
    }

    return (
        <div className="field">
            <label htmlFor={inputId}>{label}</label>
            <div className="capability-picker">
                <div className="chips" aria-live="polite">
                    {values.length === 0 && <span className="muted">None configured</span>}
                    {values.map((value) => (
                        <span key={value} className="chip capability-chip">
                            {value}
                            <button type="button" onClick={() => onChange(values.filter((v) => v !== value))} aria-label={`Remove ${value}`}>
                                ×
                            </button>
                        </span>
                    ))}
                </div>
                <div className="capability-add">
                    <input
                        id={inputId}
                        list={listId}
                        value={draft}
                        placeholder={placeholder}
                        maxLength={100}
                        onChange={(e) => setDraft(e.target.value)}
                        onKeyDown={(e) => {
                            if (e.key === 'Enter') {
                                e.preventDefault()
                                add()
                            }
                        }}
                    />
                    <datalist id={listId}>
                        {options.map((option) => (
                            <option key={option} value={option} />
                        ))}
                    </datalist>
                    <button type="button" className="btn btn-ghost btn-sm" onClick={add}>
                        Add
                    </button>
                </div>
            </div>
        </div>
    )
}
