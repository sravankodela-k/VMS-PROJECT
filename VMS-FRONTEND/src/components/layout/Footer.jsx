import { Link } from 'react-router-dom'
import Icon from './Icon'

/** Footer for public (signed-out) pages. */
export default function Footer() {
    const year = new Date().getFullYear()
    return (
        <footer className="vf-footer">
            <div className="vf-container">
                <div className="vf-footer-cta">
                    <div>
                        <h2>Ready to bring your vendors and hiring onto one platform?</h2>
                        <p>Register your company or agency in minutes and start with a verified profile.</p>
                    </div>
                    <div className="vf-footer-cta-actions">
                        <Link to="/register" className="vf-btn vf-btn-accent">Register as a client</Link>
                        <Link to="/register-vendor" className="vf-btn vf-btn-outline-light">Register as a vendor</Link>
                    </div>
                </div>

                <div className="vf-footer-grid">
                    <div>
                        <div className="vf-brand vf-brand-light">
                            <span className="vf-brand-mark">V</span>
                            <span className="vf-brand-name">VendorFlow</span>
                        </div>
                        <p className="vf-footer-text">
                            A vendor management platform that connects client companies and staffing vendors, from
                            onboarding and KYC to requirement approval.
                        </p>
                    </div>

                    <div>
                        <h3>Platform</h3>
                        <ul>
                            <li><a href="/#features">Features</a></li>
                            <li><a href="/#how-it-works">How it works</a></li>
                            <li><a href="/#security">Security</a></li>
                            <li><a href="/#faq">FAQ</a></li>
                        </ul>
                    </div>

                    <div>
                        <h3>Company</h3>
                        <ul>
                            <li><a href="/#about">About us</a></li>
                            <li><a href="/#solutions">Solutions</a></li>
                            <li><a href="/#contact">Contact</a></li>
                        </ul>
                    </div>

                    <div>
                        <h3>Get started</h3>
                        <ul>
                            <li><Link to="/login">Sign in</Link></li>
                            <li><Link to="/register">Register as a client</Link></li>
                            <li><Link to="/register-vendor">Register as a vendor</Link></li>
                            <li><Link to="/forgot-password">Forgot password</Link></li>
                        </ul>
                    </div>

                    <div id="contact">
                        <h3>Contact</h3>
                        <ul>
                            <li>
                                <a href="mailto:support@vendorflow.example" className="vf-footer-mail">
                                    <Icon name="mail" size={16} /> support@vendorflow.example
                                </a>
                            </li>
                            <li>Mon – Fri, 9:00 – 18:00 IST</li>
                        </ul>
                    </div>
                </div>

                <div className="vf-footer-bottom">
                    <span>© {year} VendorFlow. All rights reserved.</span>
                    <span>Built for transparent, compliant vendor management.</span>
                </div>
            </div>
        </footer>
    )
}