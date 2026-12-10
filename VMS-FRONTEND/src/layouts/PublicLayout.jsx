import { Outlet } from 'react-router-dom'
import Footer from '../components/layout/Footer'
import Navbar from '../components/layout/Navbar'
import '../styles/public.css'

/** Shared shell for public pages: navbar on top, footer at the bottom. */
export default function PublicLayout({ children }) {
    return (
        <div className="vf-shell">
            <Navbar />
            <main className="vf-main">{children ?? <Outlet />}</main>
            <Footer />
        </div>
    )
}