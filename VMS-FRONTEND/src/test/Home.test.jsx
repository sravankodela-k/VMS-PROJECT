import { render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import App from '../App'
import { installFakeBackend, superAdminProfile } from './fakeBackend'

let backend

function start(path = '/') {
    window.history.pushState({}, '', path)
    return render(<App />)
}

beforeEach(() => {
    backend = installFakeBackend({ accounts: {}, currentProfile: () => superAdminProfile })
})

afterEach(() => backend.restore())

describe('home page', () => {
    it('shows the home page with navbar and footer to signed-out visitors', async () => {
        start('/')
        expect(
            await screen.findByRole('heading', { level: 1, name: /hire faster with verified vendors/i }),
        ).toBeInTheDocument()

        const nav = screen.getByRole('navigation', { name: /main/i })
        expect(within(nav).getByRole('link', { name: /^home$/i })).toBeInTheDocument()
        expect(within(nav).getByRole('link', { name: /sign in/i })).toHaveAttribute('href', '/login')
        expect(within(nav).getByRole('link', { name: /register/i })).toHaveAttribute('href', '/register')

        const footer = screen.getByRole('contentinfo')
        expect(within(footer).getByRole('link', { name: /register as a vendor/i })).toHaveAttribute(
            'href',
            '/register-vendor',
        )
    })

    it('toggles the mobile menu', async () => {
        start('/')
        const toggle = await screen.findByRole('button', { name: /toggle navigation menu/i })
        expect(toggle).toHaveAttribute('aria-expanded', 'false')
        toggle.click()
        await waitFor(() => expect(toggle).toHaveAttribute('aria-expanded', 'true'))
    })
})