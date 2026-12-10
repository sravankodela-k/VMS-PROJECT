import { useEffect, useRef, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import Icon from './Icon'

const PLATFORM = [
    { href: '/#features', icon: 'layers', title: 'Features', text: 'Everything the platform covers' },
    { href: '/#how-it-works', icon: 'clipboard', title: 'How it works', text: 'From registration to hiring' },
    { href: '/#security', icon: 'shield', title: 'Security', text: 'Access control and audit trail' },
]

/** Sticky navigation bar for public (signed-out) pages. */
export default function Navbar() {
    const [open, setOpen] = useState(false) // mobile drawer
    const [dd, setDd] = useState(false) // platform dropdown (click / touch)
    const [scrolled, setScrolled] = useState(false)
    const ddRef = useRef(null)

    useEffect(() => {
        const onScroll = () => setScrolled(window.scrollY > 8)
        onScroll()
        window.addEventListener('scroll', onScroll, { passive: true })
        return () => window.removeEventListener('scroll', onScroll)
    }, [])

    useEffect(() => {
        const onClick = (e) => {
            if (ddRef.current && !ddRef.current.contains(e.target)) setDd(false)
        }
        const onKey = (e) => {
            if (e.key === 'Escape') {
                setDd(false)
                setOpen(false)
            }
        }
        document.addEventListener('mousedown', onClick)
        document.addEventListener('keydown', onKey)
        return () => {
            document.removeEventListener('mousedown', onClick)
            document.removeEventListener('keydown', onKey)
        }
    }, [])

    const close = () => {
        setOpen(false)
        setDd(false)
    }

    return (
        <header className={`vf-nav ${scrolled ? 'is-scrolled' : ''}`}>
            <div className="vf-container vf-nav-inner">
                <Link to="/" className="vf-brand" onClick={close} aria-label="VendorFlow home">
                    <span className="vf-brand-mark">V</span>
                    <span className="vf-brand-name">VendorFlow</span>
                </Link>

                <button
                    type="button"
                    className="vf-nav-toggle"
                    aria-label="Toggle navigation menu"
                    aria-expanded={open}
                    aria-controls="vf-nav-menu"
                    onClick={() => setOpen((v) => !v)}
                >
                    <Icon name={open ? 'close' : 'menu'} size={22} />
                </button>

                <nav id="vf-nav-menu" className={`vf-nav-menu ${open ? 'open' : ''}`} aria-label="Main">
                    <ul className="vf-nav-links">
                        <li>
                            <NavLink to="/" end onClick={close}>Home</NavLink>
                        </li>

                        <li ref={ddRef} className={`vf-dd ${dd ? 'open' : ''}`}>
                            <button
                                type="button"
                                className="vf-dd-btn"
                                aria-expanded={dd}
                                aria-haspopup="true"
                                onClick={() => setDd((v) => !v)}
                            >
                                Platform <Icon name="chevron" size={16} />
                            </button>
                            <div className="vf-dd-panel">
                                {PLATFORM.map((p) => (
                                    <a key={p.href} href={p.href} className="vf-dd-item" onClick={close}>
                                        <span className="vf-dd-icon"><Icon name={p.icon} size={18} /></span>
                                        <span>
                      <strong>{p.title}</strong>
                      <small>{p.text}</small>
                    </span>
                                    </a>
                                ))}
                            </div>
                        </li>

                        <li><a href="/#solutions" onClick={close}>Solutions</a></li>
                        <li><a href="/#about" onClick={close}>About us</a></li>
                        <li><a href="/#faq" onClick={close}>FAQ</a></li>
                        <li><a href="/#contact" onClick={close}>Contact</a></li>
                    </ul>

                    <div className="vf-nav-actions">
                        <Link to="/login" className="vf-btn vf-btn-text" onClick={close}>Sign in</Link>
                        <Link to="/register" className="vf-btn vf-btn-accent" onClick={close}>
                            Register now <Icon name="arrow" size={16} />
                        </Link>
                    </div>
                </nav>
            </div>
        </header>
    )
}