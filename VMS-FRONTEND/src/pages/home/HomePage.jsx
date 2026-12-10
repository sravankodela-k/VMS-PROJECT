import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Icon from '../../components/layout/Icon'

const STATS = [
    { value: '4', label: 'Connected modules', text: 'Access, clients, vendors and requirements' },
    { value: '3', label: 'Empanelment tiers', text: 'Gold, Silver and Bronze vendors' },
    { value: 'N', label: 'Approval levels', text: 'Configurable per client' },
    { value: '100%', label: 'Audit trail', text: 'Every status change recorded' },
]

const FEATURES = [
    {
        icon: 'building',
        title: 'Client onboarding',
        text: 'Companies register with KYC documents. Staff review each document and approve or reject with a reason.',
        wide: true,
    },
    {
        icon: 'award',
        title: 'Vendor empanelment',
        text: 'Verify agencies, assign Gold, Silver or Bronze tiers and keep agreements and replacement terms on record.',
    },
    {
        icon: 'clipboard',
        title: 'Hiring requirements',
        text: 'Skills, experience, budget, openings and priority in one structured form, tracked from draft to closure.',
    },
    {
        icon: 'checkcircle',
        title: 'Multi-level approvals',
        text: 'Set a default approval chain or a different one for each client, with comments and decisions on record.',
        wide: true,
    },
    {
        icon: 'bell',
        title: 'Notifications',
        text: 'In-app alerts and email when something needs your attention.',
    },
    {
        icon: 'layers',
        title: 'Master data',
        text: 'Skills, locations, work modes and currencies are managed in one place.',
    },
]

const STEPS = [
    { title: 'Register', text: 'A client company or vendor agency signs up and uploads its documents.' },
    { title: 'Get verified', text: 'VMS staff review the documents and approve the registration.' },
    { title: 'Post requirements', text: 'Approved clients create requirements and send them for approval.' },
    { title: 'Hire with confidence', text: 'Approved requirements open up for allocation to empanelled vendors.' },
]

const ROLES = [
    {
        id: 'clients',
        label: 'For clients',
        title: 'Raise requirements without the paperwork',
        points: [
            'Register once and manage company profile, billing and contacts',
            'Create requirements with mandatory and optional skills',
            'Follow every approval level and read the full history',
            'Browse approved vendors and manage your own users',
        ],
        to: '/register',
        cta: 'Register as a client',
    },
    {
        id: 'vendors',
        label: 'For vendors',
        title: 'Get empanelled and stay compliant',
        points: [
            'Submit your agency profile, KYC and signed agreement',
            'Keep bank details encrypted and your team accounts organised',
            'See your tier, agreements and status history',
            'View the requirements allocated to your agency',
        ],
        to: '/register-vendor',
        cta: 'Register as a vendor',
    },
    {
        id: 'staff',
        label: 'For VMS staff',
        title: 'Review, approve and stay in control',
        points: [
            'One queue for client, vendor and requirement approvals',
            'Roles and permissions you can change without code',
            'Session, login and security-event monitoring',
            'Configurable approval workflows and master data',
        ],
        to: '/login',
        cta: 'Sign in',
    },
]

const VALUES = [
    { icon: 'shield', title: 'Compliance first', text: 'Documents are verified before anyone can transact.' },
    { icon: 'layers', title: 'One source of truth', text: 'Clients, vendors and requirements live in a single system.' },
    { icon: 'users', title: 'Clear ownership', text: 'Every approval and change is tied to a person and a time.' },
]

const SECURITY = [
    'Role and permission based access on every screen and API call',
    'Optional email one-time passcode at sign-in',
    'Session management and login history for every user',
    'Bank account numbers stored encrypted',
    'Rate limiting on public registration and sign-in',
    'Audit trail and status history for important changes',
]

const FAQS = [
    {
        q: 'What is VendorFlow?',
        a: 'VendorFlow is a vendor management platform. Client companies and staffing vendors register, get verified by VMS staff, and then manage hiring requirements and approvals in one place.',
    },
    {
        q: 'Who can register?',
        a: 'Any client company or staffing agency can register. New registrations are reviewed by staff, and you can sign in right away to follow the status and upload documents.',
    },
    {
        q: 'How do requirement approvals work?',
        a: 'When a requirement is submitted it goes through the approval levels configured for the client, such as Super Admin or Client Admin. Each level can approve or reject with a comment. After the last level it opens for allocation.',
    },
    {
        q: 'What happens if my registration is rejected?',
        a: 'You will receive the reason by notification and email. You can correct the details, replace documents and resubmit for review.',
    },
    {
        q: 'How is my data protected?',
        a: 'Access is controlled by roles and permissions, sessions are tracked, bank account numbers are encrypted, and important actions are recorded in an audit trail.',
    },
]

function useReveal() {
    useEffect(() => {
        const items = Array.from(document.querySelectorAll('[data-reveal]'))
        if (!('IntersectionObserver' in window)) {
            items.forEach((el) => el.classList.add('is-in'))
            return undefined
        }
        const io = new IntersectionObserver(
            (entries) => {
                entries.forEach((e) => {
                    if (e.isIntersecting) {
                        e.target.classList.add('is-in')
                        io.unobserve(e.target)
                    }
                })
            },
            { threshold: 0.12 },
        )
        items.forEach((el) => io.observe(el))
        return () => io.disconnect()
    }, [])
}

export default function HomePage() {
    const [role, setRole] = useState('clients')
    const active = ROLES.find((r) => r.id === role)
    useReveal()

    return (
        <>
            {/* Hero */}
            <section className="vf-hero">
                <div className="vf-hero-glow" aria-hidden="true" />
                <div className="vf-container vf-hero-grid">
                    <div className="vf-hero-copy">
            <span className="vf-badge">
              <span className="vf-badge-dot" /> Vendor management platform
            </span>
                        <h1>
                            Hire faster with <span className="vf-grad">verified vendors</span> and approved
                            requirements
                        </h1>
                        <p className="vf-lead">
                            VendorFlow brings client companies and staffing vendors onto one governed workflow, from KYC and
                            empanelment to multi-level requirement approval.
                        </p>
                        <div className="vf-hero-cta">
                            <Link to="/register" className="vf-btn vf-btn-accent vf-btn-lg">
                                Register as a client <Icon name="arrow" size={18} />
                            </Link>
                            <Link to="/register-vendor" className="vf-btn vf-btn-outline-light vf-btn-lg">
                                Register as a vendor
                            </Link>
                        </div>
                        <p className="vf-hero-signin">
                            Already have an account? <Link to="/login">Sign in</Link>
                        </p>
                        <ul className="vf-hero-trust">
                            <li><Icon name="shield" size={16} /> Role-based access</li>
                            <li><Icon name="lock" size={16} /> Encrypted bank details</li>
                            <li><Icon name="layers" size={16} /> Full audit trail</li>
                        </ul>
                    </div>
                </div>
            </section>

            {/* Stats */}
            <section className="vf-stats-wrap">
                <div className="vf-container vf-stats" data-reveal>
                    {STATS.map((s) => (
                        <div key={s.label} className="vf-stat">
                            <strong>{s.value}</strong>
                            <span>{s.label}</span>
                            <small>{s.text}</small>
                        </div>
                    ))}
                </div>
            </section>

            {/* About */}
            <section id="about" className="vf-section">
                <div className="vf-container vf-about">
                    <div data-reveal>
                        <p className="vf-eyebrow">About us</p>
                        <h2 className="vf-h2">One platform for the whole vendor relationship</h2>
                        <p className="vf-text">
                            Hiring through staffing vendors often means scattered documents, email approvals and no clear record of
                            who decided what. VendorFlow replaces that with a single system where every company and agency is
                            verified, every requirement is approved through a defined chain, and every change is recorded.
                        </p>
                        <p className="vf-text">
                            We built it for the people on all sides of the process: clients who need talent, vendors who supply it,
                            and the staff who keep it compliant.
                        </p>
                        <a href="/#contact" className="vf-link">
                            Talk to us <Icon name="arrow" size={16} />
                        </a>
                    </div>
                    <div className="vf-values" data-reveal>
                        {VALUES.map((v) => (
                            <div key={v.title} className="vf-value">
                                <span className="vf-icon"><Icon name={v.icon} size={20} /></span>
                                <div>
                                    <h3>{v.title}</h3>
                                    <p>{v.text}</p>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            </section>

            {/* Features */}
            <section id="features" className="vf-section vf-section-tint">
                <div className="vf-container">
                    <div className="vf-head" data-reveal>
                        <p className="vf-eyebrow">Features</p>
                        <h2 className="vf-h2">Everything the workflow needs</h2>
                        <p className="vf-sub">From first registration to an approved, open requirement.</p>
                    </div>
                    <div className="vf-bento">
                        {FEATURES.map((f) => (
                            <article key={f.title} className={`vf-card ${f.wide ? 'vf-card-wide' : ''}`} data-reveal>
                                <span className="vf-icon"><Icon name={f.icon} size={22} /></span>
                                <h3>{f.title}</h3>
                                <p>{f.text}</p>
                            </article>
                        ))}
                    </div>
                </div>
            </section>

            {/* How it works */}
            <section id="how-it-works" className="vf-section">
                <div className="vf-container">
                    <div className="vf-head" data-reveal>
                        <p className="vf-eyebrow">How it works</p>
                        <h2 className="vf-h2">Four steps from sign-up to hiring</h2>
                    </div>
                    <ol className="vf-steps">
                        {STEPS.map((s, i) => (
                            <li key={s.title} className="vf-step" data-reveal>
                                <span className="vf-step-no">{i + 1}</span>
                                <h3>{s.title}</h3>
                                <p>{s.text}</p>
                            </li>
                        ))}
                    </ol>
                </div>
            </section>

            {/* Solutions */}
            <section id="solutions" className="vf-section vf-section-tint">
                <div className="vf-container">
                    <div className="vf-head" data-reveal>
                        <p className="vf-eyebrow">Solutions</p>
                        <h2 className="vf-h2">Built for every role</h2>
                    </div>
                    <div className="vf-tabs" role="tablist" aria-label="Solutions by role">
                        {ROLES.map((r) => (
                            <button
                                key={r.id}
                                type="button"
                                role="tab"
                                aria-selected={role === r.id}
                                className={`vf-tab ${role === r.id ? 'active' : ''}`}
                                onClick={() => setRole(r.id)}
                            >
                                {r.label}
                            </button>
                        ))}
                    </div>
                    <div className="vf-tabpanel" role="tabpanel" key={active.id}>
                        <div>
                            <h3>{active.title}</h3>
                            <ul className="vf-checks">
                                {active.points.map((p) => (
                                    <li key={p}>
                                        <span><Icon name="check" size={14} /></span>
                                        {p}
                                    </li>
                                ))}
                            </ul>
                            <Link to={active.to} className="vf-btn vf-btn-primary">
                                {active.cta} <Icon name="arrow" size={16} />
                            </Link>
                        </div>
                        <div className="vf-tabpanel-art" aria-hidden="true">
                            <div className="vf-orb vf-orb-1" />
                            <div className="vf-orb vf-orb-2" />
                            <Icon name={active.id === 'clients' ? 'building' : active.id === 'vendors' ? 'award' : 'shield'} size={72} />
                        </div>
                    </div>
                </div>
            </section>

            {/* Security */}
            <section id="security" className="vf-section vf-dark">
                <div className="vf-container vf-security">
                    <div data-reveal>
                        <p className="vf-eyebrow vf-eyebrow-light">Security</p>
                        <h2 className="vf-h2 vf-h2-light">Access you can control, changes you can trace</h2>
                        <p className="vf-text vf-text-light">
                            Sensitive business and banking information deserves more than a shared spreadsheet. VendorFlow builds
                            access control and traceability into every workflow.
                        </p>
                    </div>
                    <ul className="vf-sec-list" data-reveal>
                        {SECURITY.map((s) => (
                            <li key={s}>
                                <span><Icon name="check" size={14} /></span>
                                {s}
                            </li>
                        ))}
                    </ul>
                </div>
            </section>

            {/* FAQ */}
            <section id="faq" className="vf-section">
                <div className="vf-container vf-faq-wrap">
                    <div className="vf-head" data-reveal>
                        <p className="vf-eyebrow">FAQ</p>
                        <h2 className="vf-h2">Common questions</h2>
                    </div>
                    <div className="vf-faq" data-reveal>
                        {FAQS.map((f) => (
                            <details key={f.q} className="vf-faq-item">
                                <summary>
                                    {f.q}
                                    <Icon name="chevron" size={18} />
                                </summary>
                                <p>{f.a}</p>
                            </details>
                        ))}
                    </div>
                </div>
            </section>
        </>
    )
}