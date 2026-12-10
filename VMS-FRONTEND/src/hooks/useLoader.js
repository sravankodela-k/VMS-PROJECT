import { useCallback, useEffect, useState } from 'react'

/** Loads data with `loader()` whenever `deps` change; call reload() to refresh after a change. */
export function useLoader(loader, deps) {
  const [state, setState] = useState({ data: null, loading: true, error: '' })
  const [tick, setTick] = useState(0)

  useEffect(() => {
    let cancelled = false
    setState((s) => ({ ...s, loading: true }))
    loader()
      .then((data) => { if (!cancelled) setState({ data, loading: false, error: '' }) })
      .catch((e) => { if (!cancelled) setState({ data: null, loading: false, error: e.message }) })
    return () => { cancelled = true }
    // loader is recreated on every render; only the explicit deps (and reload) should trigger a fetch
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  return { ...state, reload }
}
