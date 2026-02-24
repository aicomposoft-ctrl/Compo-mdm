import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authApi, demoApi } from '../services/api';

function Login() {
  const navigate = useNavigate();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('admin');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setLoading(true);
      setError(null);
      const response = await authApi.login({ username, password });
      localStorage.setItem('auth_token', response.token);
      localStorage.setItem('auth_username', response.username);
      localStorage.setItem('auth_user_id', response.userId);
      localStorage.setItem('auth_role', response.role);
      navigate('/');
    } catch (err: any) {
      console.error('Login error:', err);
      if (err.code === 'ERR_NETWORK' || err.message?.includes('Network Error') || !err.response) {
        setError('Backend недоступен. Убедитесь, что backend запущен на порту 8080 с профилем local.');
      } else if (err.response?.status === 401) {
        setError('Неверный логин или пароль. Используйте admin/admin для MVP.');
      } else if (err.response?.status === 500) {
        const serverMsg = err.response?.data?.error || err.response?.data?.message;
        const baseMsg = serverMsg ? `Ошибка сервера: ${serverMsg}.` : 'Ошибка сервера при входе.';
        setError(baseMsg);
        demoApi.checkAdmin()
          .then((r) => setError(`${baseMsg} ${r.message}`))
          .catch(() => setError(`${baseMsg} Убедитесь, что backend запущен с профилем local (порт 8080) и подождите 1–2 мин после старта.`));
      } else {
        const detail = err.response?.data?.message || err.response?.data?.error || err.message;
        setError(`Ошибка при входе: ${detail || 'Попробуйте позже'}`);
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page" style={{ maxWidth: 400, margin: '3rem auto' }}>
      <h2 style={{ marginBottom: '1.5rem' }}>Вход в MDM System</h2>
      {error && (
        <div className="error-banner" style={{ marginBottom: '1rem' }}>
          {error}
        </div>
      )}
      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label className="form-label">Логин</label>
          <input
            type="text"
            className="form-input"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
          />
        </div>
        <div className="form-group" style={{ marginTop: '1rem' }}>
          <label className="form-label">Пароль</label>
          <input
            type="password"
            className="form-input"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
          />
        </div>
        <div className="form-actions" style={{ marginTop: '1.5rem' }}>
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Вход...' : 'Войти'}
          </button>
        </div>
        <div style={{ marginTop: '1rem', fontSize: '0.85rem', color: '#7f8c8d' }}>
          Для MVP используйте логин <strong>admin</strong> и пароль <strong>admin</strong>.
        </div>
      </form>
    </div>
  );
}

export default Login;

