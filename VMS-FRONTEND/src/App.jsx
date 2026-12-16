import { BrowserRouter, Route, Routes } from 'react-router-dom'

import { AuthProvider } from './context/AuthContext'
import { ToastProvider } from './context/ToastContext'

import PublicLayout from './layouts/PublicLayout'
import RoleLayout from './layouts/RoleLayout'

// Authentication pages
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage'
import LoginPage from './pages/auth/LoginPage'
import ResetPasswordPage from './pages/auth/ResetPasswordPage'

// Home (public landing page)
import HomePage from './pages/home/HomePage'

// Dashboard
import DashboardPage from './pages/dashboard/DashboardPage'

// Client pages
import ClientDetailPage from './pages/clients/ClientDetailPage'
import ClientsPage from './pages/clients/ClientsPage'
import MyCompanyPage from './pages/clients/MyCompanyPage'
import RegisterClientPage from './pages/clients/RegisterClientPage'

// Error pages
import ForbiddenPage from './pages/errors/ForbiddenPage'
import NotFoundPage from './pages/errors/NotFoundPage'

// Requirement pages - Module 4
import ApprovalWorkflowPage from './pages/requirements/ApprovalWorkflowPage'
import MasterDataPage from './pages/requirements/MasterDataPage'
import RequirementDetailPage from './pages/requirements/RequirementDetailPage'
import RequirementFormPage from './pages/requirements/RequirementFormPage'
import RequirementsPage from './pages/requirements/RequirementsPage'







import AllocateVendorsPage from './pages/allocations/AllocateVendorsPage'
import AllocationDetailPage from './pages/allocations/AllocationDetailPage'
import AllocationRulesPage from './pages/allocations/AllocationRulesPage'
import AllocationsPage from './pages/allocations/AllocationsPage'



// Vendor pages
import ApprovedVendorsPage from './pages/vendors/ApprovedVendorsPage'
import MyAgencyPage from './pages/vendors/MyAgencyPage'
import RegisterVendorPage from './pages/vendors/RegisterVendorPage'
import VendorDetailPage from './pages/vendors/VendorDetailPage'
import VendorsPage from './pages/vendors/VendorsPage'

// Other pages
import NotificationsPage from './pages/notifications/NotificationsPage'
import PermissionsPage from './pages/permissions/PermissionsPage'
import ChangePasswordPage from './pages/profile/ChangePasswordPage'
import MyLoginHistoryPage from './pages/profile/MyLoginHistoryPage'
import MySessionsPage from './pages/profile/MySessionsPage'
import ProfilePage from './pages/profile/ProfilePage'
import RolesPage from './pages/roles/RolesPage'
import SecurityEventsPage from './pages/security/SecurityEventsPage'
import UsersPage from './pages/users/UsersPage'

// Route protection
import ProtectedRoute from './routes/ProtectedRoute'
import PublicOnlyRoute from './routes/PublicOnlyRoute'
import RoleRoute from './routes/RoleRoute'

export default function App() {
    return (
        <BrowserRouter>
            <ToastProvider>
                <AuthProvider>
                    <Routes>

                        {/* Public routes */}
                        <Route
                            path="/"
                            element={
                                <PublicOnlyRoute>
                                    <PublicLayout>
                                        <HomePage />
                                    </PublicLayout>
                                </PublicOnlyRoute>
                            }
                        />

                        <Route
                            path="/login"
                            element={
                                <PublicOnlyRoute>
                                    <LoginPage />
                                </PublicOnlyRoute>
                            }
                        />


                        <Route path="/allocations" element={<ProtectedRoute allowClient anyPermission={['ALLOCATION_VIEW','ALLOCATION_VIEW_OWN']}><AllocationsPage /></ProtectedRoute>} />
                        <Route path="/allocations/:id" element={<ProtectedRoute allowClient anyPermission={['ALLOCATION_VIEW','ALLOCATION_VIEW_OWN']}><AllocationDetailPage /></ProtectedRoute>} />
                        <Route path="/requirements/:id/allocate" element={<ProtectedRoute permission="ALLOCATION_CREATE"><AllocateVendorsPage /></ProtectedRoute>} />
                        <Route path="/allocation-rules" element={<ProtectedRoute permission="ALLOCATION_RULE_MANAGE"><AllocationRulesPage /></ProtectedRoute>} />

                        <Route
                            path="/register"
                            element={
                                <PublicOnlyRoute>
                                    <RegisterClientPage />
                                </PublicOnlyRoute>
                            }
                        />

                        <Route
                            path="/register-vendor"
                            element={
                                <PublicOnlyRoute>
                                    <RegisterVendorPage />
                                </PublicOnlyRoute>
                            }
                        />

                        <Route
                            path="/forgot-password"
                            element={
                                <PublicOnlyRoute>
                                    <ForgotPasswordPage />
                                </PublicOnlyRoute>
                            }
                        />

                        <Route
                            path="/reset-password"
                            element={
                                <PublicOnlyRoute>
                                    <ResetPasswordPage />
                                </PublicOnlyRoute>
                            }
                        />

                        {/* Authenticated routes */}
                        <Route
                            element={
                                <ProtectedRoute>
                                    <RoleLayout />
                                </ProtectedRoute>
                            }
                        >

                            <Route path="/dashboard" element={<DashboardPage />} />

                            {/* Profile */}
                            <Route path="/profile" element={<ProfilePage />} />
                            <Route path="/change-password" element={<ChangePasswordPage />} />
                            <Route path="/sessions" element={<MySessionsPage />} />
                            <Route path="/login-history" element={<MyLoginHistoryPage />} />

                            {/* Notifications and errors */}
                            <Route path="/notifications" element={<NotificationsPage />} />
                            <Route path="/forbidden" element={<ForbiddenPage />} />

                            {/* Client */}
                            <Route
                                path="/company"
                                element={
                                    <ProtectedRoute clientOnly>
                                        <MyCompanyPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/clients"
                                element={
                                    <ProtectedRoute permission="CLIENT_VIEW">
                                        <ClientsPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/clients/:id"
                                element={
                                    <ProtectedRoute permission="CLIENT_VIEW">
                                        <ClientDetailPage />
                                    </ProtectedRoute>
                                }
                            />

                            {/* Vendor */}
                            <Route
                                path="/agency"
                                element={
                                    <RoleRoute role="VENDOR">
                                        <MyAgencyPage />
                                    </RoleRoute>
                                }
                            />

                            <Route
                                path="/approved-vendors"
                                element={
                                    <RoleRoute role="CLIENT">
                                        <ApprovedVendorsPage />
                                    </RoleRoute>
                                }
                            />

                            <Route
                                path="/vendors"
                                element={
                                    <ProtectedRoute permission="VENDOR_VIEW">
                                        <VendorsPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/vendors/:id"
                                element={
                                    <ProtectedRoute permission="VENDOR_VIEW">
                                        <VendorDetailPage />
                                    </ProtectedRoute>
                                }
                            />

                            {/* Requirements - Module 4 */}
                            <Route
                                path="/requirements"
                                element={
                                    <ProtectedRoute
                                        allowClient
                                        anyPermission={[
                                            'REQUIREMENT_VIEW',
                                            'REQUIREMENT_VIEW_ALLOCATED'
                                        ]}
                                    >
                                        <RequirementsPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/requirements/new"
                                element={
                                    <ProtectedRoute
                                        allowClient
                                        permission="REQUIREMENT_CREATE"
                                    >
                                        <RequirementFormPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/requirements/:id"
                                element={
                                    <ProtectedRoute
                                        allowClient
                                        anyPermission={[
                                            'REQUIREMENT_VIEW',
                                            'REQUIREMENT_VIEW_ALLOCATED'
                                        ]}
                                    >
                                        <RequirementDetailPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/requirements/:id/edit"
                                element={
                                    <ProtectedRoute
                                        allowClient
                                        permission="REQUIREMENT_CREATE"
                                    >
                                        <RequirementFormPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/approval-levels"
                                element={
                                    <ProtectedRoute permission="APPROVAL_CONFIG_MANAGE">
                                        <ApprovalWorkflowPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/master-data"
                                element={
                                    <ProtectedRoute permission="MASTER_DATA_MANAGE">
                                        <MasterDataPage />
                                    </ProtectedRoute>
                                }
                            />

                            {/* Users and roles */}
                            <Route
                                path="/users"
                                element={
                                    <ProtectedRoute permission="USER_VIEW">
                                        <UsersPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/roles"
                                element={
                                    <ProtectedRoute permission="ROLE_VIEW">
                                        <RolesPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/permissions"
                                element={
                                    <ProtectedRoute permission="PERMISSION_VIEW">
                                        <PermissionsPage />
                                    </ProtectedRoute>
                                }
                            />

                            <Route
                                path="/security-events"
                                element={
                                    <ProtectedRoute permission="SECURITY_EVENT_VIEW_ALL">
                                        <SecurityEventsPage />
                                    </ProtectedRoute>
                                }
                            />

                        </Route>

                        {/* Not found */}
                        <Route path="*" element={<NotFoundPage />} />

                    </Routes>
                </AuthProvider>
            </ToastProvider>
        </BrowserRouter>
    )
}
