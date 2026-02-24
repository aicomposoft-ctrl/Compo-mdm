import { BrowserRouter as Router, Routes, Route, Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import ModelsList from './pages/ModelsList'
import CreateModel from './pages/CreateModel'
import EditModel from './pages/EditModel'
import ModelDetails from './pages/ModelDetails'
import VisualModelEditor from './pages/VisualModelEditor'
import RecordsList from './pages/RecordsList'
import CreateRecord from './pages/CreateRecord'
import EditRecord from './pages/EditRecord'
import RecordDetails from './pages/RecordDetails'
import RecordVersions from './pages/RecordVersions'
import CreateTaxonomy from './pages/CreateTaxonomy'
import TaxonomyCategories from './pages/TaxonomyCategories'
import UsersList from './pages/UsersList'
import AuditLogPage from './pages/AuditLogPage'
import DuplicatesPage from './pages/DuplicatesPage'
import DataSourcesPage from './pages/DataSourcesPage'
import RawDataPage from './pages/RawDataPage'
import DataMappingsPage from './pages/DataMappingsPage'
import IntegrationMonitoringPage from './pages/IntegrationMonitoringPage'
import DashboardPage from './pages/DashboardPage'
import Login from './pages/Login'
import './styles/App.css'

function App() {
  return (
    <Router>
      <div className="app">
        <Header />

        <main className="app-main">
          <div className="container">
            <Routes>
              <Route path="/login" element={<Login />} />

              <Route
                path="/"
                element={
                  <RequireAuth>
                    <ModelsList />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/create"
                element={
                  <RequireAuth>
                    <CreateModel />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:id/edit"
                element={
                  <RequireAuth>
                    <EditModel />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:id"
                element={
                  <RequireAuth>
                    <ModelDetails />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:id/visual-editor"
                element={
                  <RequireAuth>
                    <VisualModelEditor />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/records"
                element={
                  <RequireAuth>
                    <RecordsList />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/records/create"
                element={
                  <RequireAuth>
                    <CreateRecord />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/records/:id"
                element={
                  <RequireAuth>
                    <RecordDetails />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/records/:id/edit"
                element={
                  <RequireAuth>
                    <EditRecord />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/records/:id/versions"
                element={
                  <RequireAuth>
                    <RecordVersions />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/taxonomies/create"
                element={
                  <RequireAuth>
                    <CreateTaxonomy />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/taxonomies/:taxonomyId"
                element={
                  <RequireAuth>
                    <TaxonomyCategories />
                  </RequireAuth>
                }
              />
              <Route
                path="/users"
                element={
                  <RequireAdmin>
                    <UsersList />
                  </RequireAdmin>
                }
              />
              <Route
                path="/audit"
                element={
                  <RequireAuth>
                    <AuditLogPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/duplicates"
                element={
                  <RequireAuth>
                    <DuplicatesPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/data-sources"
                element={
                  <RequireAuth>
                    <DataSourcesPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/raw-data"
                element={
                  <RequireAuth>
                    <RawDataPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/data-sources/:dataSourceId/raw-data"
                element={
                  <RequireAuth>
                    <RawDataPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/data-mappings"
                element={
                  <RequireAuth>
                    <DataMappingsPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/data-sources/:dataSourceId/mappings"
                element={
                  <RequireAuth>
                    <DataMappingsPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/models/:modelId/mappings"
                element={
                  <RequireAuth>
                    <DataMappingsPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/integration-monitoring"
                element={
                  <RequireAuth>
                    <IntegrationMonitoringPage />
                  </RequireAuth>
                }
              />
              <Route
                path="/dashboard"
                element={
                  <RequireAuth>
                    <DashboardPage />
                  </RequireAuth>
                }
              />
            </Routes>
          </div>
        </main>

        <footer className="app-footer">
          <div className="container">
            <p>Compo AI-Powered MDM v1.0.0-SNAPSHOT</p>
          </div>
        </footer>
      </div>
    </Router>
  )
}

function Header() {
  const navigate = useNavigate()

  const token = typeof window !== 'undefined' ? localStorage.getItem('auth_token') : null
  const username = typeof window !== 'undefined' ? localStorage.getItem('auth_username') : null
  const role = typeof window !== 'undefined' ? localStorage.getItem('auth_role') : null

  const isAdmin = role === 'ADMIN'

  const handleLogout = () => {
    localStorage.removeItem('auth_token')
    localStorage.removeItem('auth_username')
    localStorage.removeItem('auth_user_id')
    localStorage.removeItem('auth_role')
    navigate('/login')
  }

  return (
    <header className="app-header">
      <div className="container">
        <h1 style={{ margin: 0, fontSize: '1.5rem', fontWeight: 600, letterSpacing: '0.5px' }}>
          <span style={{ color: '#4CAF50' }}>Compo</span>
          <span style={{ color: '#2196F3', marginLeft: '0.25rem' }}>MDM</span>
        </h1>
        <nav>
          <Link to="/dashboard">Дашборд</Link>
          <Link to="/">Модели</Link>
          <Link to="/models/create">Создать модель</Link>
          {token && <Link to="/audit">История изменений</Link>}
          {token && <Link to="/data-sources">Источники данных</Link>}
          {token && <Link to="/data-mappings">Маппинг данных</Link>}
          {token && <Link to="/integration-monitoring">Мониторинг интеграций</Link>}
          {token && isAdmin && <Link to="/users">Пользователи</Link>}
        </nav>
        <div>
          {token ? (
            <>
              <span style={{ marginRight: '1rem' }}>
                {username} {isAdmin ? '(ADMIN)' : ''}
              </span>
              <button className="btn btn-secondary" onClick={handleLogout}>
                Выйти
              </button>
            </>
          ) : (
            <Link to="/login" className="btn btn-secondary">
              Войти
            </Link>
          )}
        </div>
      </div>
    </header>
  )
}

function RequireAuth({ children }: { children: JSX.Element }) {
  const location = useLocation()
  const token = typeof window !== 'undefined' ? localStorage.getItem('auth_token') : null

  if (!token) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  return children
}

function RequireAdmin({ children }: { children: JSX.Element }) {
  const location = useLocation()
  const token = typeof window !== 'undefined' ? localStorage.getItem('auth_token') : null
  const role = typeof window !== 'undefined' ? localStorage.getItem('auth_role') : null

  if (!token) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  if (role !== 'ADMIN') {
    return <Navigate to="/" replace />
  }

  return children
}

export default App
