import { useState, useEffect } from 'react';
import { usersApi } from '../services/api';
import { User, CreateUserRequest, UpdateUserRequest, UserRole } from '../types';
import '../styles/UsersList.css';

function UsersList() {
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [editingUser, setEditingUser] = useState<User | null>(null);

  // Форма создания
  const [createForm, setCreateForm] = useState<CreateUserRequest>({
    username: '',
    password: '',
    email: '',
    role: UserRole.USER,
  });

  // Форма редактирования
  const [editForm, setEditForm] = useState<UpdateUserRequest>({});

  useEffect(() => {
    loadUsers();
  }, []);

  const loadUsers = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await usersApi.getAll();
      setUsers(data);
    } catch (err: any) {
      let errorMessage = 'Ошибка при загрузке пользователей';
      
      if (err.response) {
        // Сервер ответил с ошибкой
        if (err.response.status === 500) {
          errorMessage = 'Ошибка сервера. Проверьте, что backend запущен и база данных настроена.';
        } else if (err.response.status === 403) {
          errorMessage = 'Недостаточно прав доступа. Требуется роль ADMIN.';
        } else if (err.response.status === 401) {
          errorMessage = 'Необходима авторизация. Пожалуйста, войдите в систему.';
        } else {
          errorMessage = err.response?.data?.message || 
                        err.response?.data?.error ||
                        `Ошибка ${err.response.status}: ${err.response.statusText}`;
        }
      } else if (err.request) {
        // Запрос был отправлен, но ответа не получено
        errorMessage = 'Не удалось подключиться к серверу. Проверьте, что backend запущен на http://localhost:8080';
      } else {
        // Ошибка при настройке запроса
        errorMessage = err.message || 'Ошибка при загрузке пользователей';
      }
      
      setError(errorMessage);
      console.error('Error loading users:', err);
      console.error('Error details:', {
        status: err.response?.status,
        statusText: err.response?.statusText,
        data: err.response?.data,
        message: err.message,
        request: err.request
      });
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setError(null);
      await usersApi.create(createForm);
      setShowCreateModal(false);
      setCreateForm({ username: '', password: '', email: '', role: UserRole.USER });
      await loadUsers();
    } catch (err: any) {
      let errorMessage = 'Ошибка при создании пользователя';
      
      if (err.response) {
        if (err.response.status === 500) {
          errorMessage = 'Ошибка сервера. Проверьте, что backend запущен и база данных настроена.';
        } else if (err.response.status === 403) {
          errorMessage = 'Недостаточно прав доступа. Требуется роль ADMIN.';
        } else if (err.response.status === 400) {
          errorMessage = err.response?.data?.message || 'Ошибка валидации данных';
        } else {
          errorMessage = err.response?.data?.message || 
                        err.response?.data?.error ||
                        `Ошибка ${err.response.status}: ${err.response.statusText}`;
        }
      } else if (err.request) {
        errorMessage = 'Не удалось подключиться к серверу. Проверьте, что backend запущен.';
      } else {
        errorMessage = err.message || 'Ошибка при создании пользователя';
      }
      
      setError(errorMessage);
      console.error('Error creating user:', err);
      console.error('Error details:', {
        status: err.response?.status,
        statusText: err.response?.statusText,
        data: err.response?.data,
        message: err.message
      });
    }
  };

  const handleEdit = (user: User) => {
    setEditingUser(user);
    setEditForm({
      username: user.username,
      email: user.email,
      role: user.role,
      enabled: user.enabled,
    });
    setShowEditModal(true);
  };

  const handleUpdate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingUser) return;

    try {
      setError(null);
      await usersApi.update(editingUser.id, editForm);
      setShowEditModal(false);
      setEditingUser(null);
      setEditForm({});
      loadUsers();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при обновлении пользователя');
      console.error('Error updating user:', err);
    }
  };

  const handleDelete = async (id: string, username: string) => {
    if (!window.confirm(`Вы уверены, что хотите удалить пользователя "${username}"?`)) {
      return;
    }

    try {
      setError(null);
      await usersApi.delete(id);
      loadUsers();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при удалении пользователя');
      console.error('Error deleting user:', err);
    }
  };

  return (
    <div className="users-list">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Управление пользователями</h2>
          <button
            onClick={() => {
              console.log('Create button clicked, showCreateModal:', showCreateModal);
              setShowCreateModal(true);
            }}
            className="btn btn-primary"
          >
            + Создать пользователя
          </button>
        </div>

        {error && (
          <div className="error-banner" style={{ margin: '1rem', padding: '1rem', backgroundColor: '#f8d7da', borderRadius: '4px', color: '#721c24' }}>
            <strong>Ошибка:</strong> {error}
            <button 
              onClick={loadUsers} 
              className="btn btn-sm" 
              style={{ marginLeft: '1rem' }}
            >
              Обновить
            </button>
          </div>
        )}

        {loading && (
          <div className="loading" style={{ padding: '2rem', textAlign: 'center' }}>
            Загрузка пользователей...
          </div>
        )}

        {!loading && users.length === 0 && !error ? (
          <div className="empty-state">
            <p>Пользователи не найдены</p>
            <button
              onClick={() => setShowCreateModal(true)}
              className="btn btn-primary"
            >
              Создать первого пользователя
            </button>
          </div>
        ) : !loading && users.length > 0 ? (
          <div className="users-table-container">
            <table className="users-table">
              <thead>
                <tr>
                  <th>Имя пользователя</th>
                  <th>Email</th>
                  <th>Роль</th>
                  <th>Статус</th>
                  <th>Последний вход</th>
                  <th>Создан</th>
                  <th>Действия</th>
                </tr>
              </thead>
              <tbody>
                {users.map((user) => (
                  <tr key={user.id}>
                    <td>{user.username}</td>
                    <td>{user.email}</td>
                    <td>
                      <span className={`role-badge role-${user.role.toLowerCase()}`}>
                        {user.role === UserRole.ADMIN ? 'Администратор' : 'Пользователь'}
                      </span>
                    </td>
                    <td>
                      <span className={`status-badge status-${user.enabled ? 'active' : 'disabled'}`}>
                        {user.enabled ? 'Активен' : 'Заблокирован'}
                      </span>
                    </td>
                    <td>
                      {user.lastLogin
                        ? new Date(user.lastLogin).toLocaleString('ru-RU')
                        : 'Никогда'}
                    </td>
                    <td>
                      {new Date(user.createdAt).toLocaleDateString('ru-RU')}
                    </td>
                    <td>
                      <div className="user-actions">
                        <button
                          onClick={() => handleEdit(user)}
                          className="btn btn-sm btn-link"
                          title="Редактировать"
                        >
                          ✏️
                        </button>
                        <button
                          onClick={() => handleDelete(user.id, user.username)}
                          className="btn btn-sm btn-danger"
                          title="Удалить"
                        >
                          🗑️
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}
      </div>

      {/* Модальное окно создания */}
      {showCreateModal && (
        <div 
          className="modal-overlay" 
          onClick={() => {
            console.log('Modal overlay clicked');
            setShowCreateModal(false);
          }}
          style={{ zIndex: 1000 }}
        >
          <div 
            className="modal-content" 
            onClick={(e) => {
              console.log('Modal content clicked');
              e.stopPropagation();
            }}
            style={{ zIndex: 1001 }}
          >
            <div className="modal-header">
              <h3>Создать пользователя</h3>
              <button
                onClick={() => setShowCreateModal(false)}
                className="btn btn-sm btn-secondary"
              >
                ×
              </button>
            </div>
            <form onSubmit={handleCreate}>
              <div className="modal-body">
                <div className="form-group">
                  <label className="form-label">Имя пользователя *</label>
                  <input
                    type="text"
                    className="form-input"
                    value={createForm.username}
                    onChange={(e) => setCreateForm({ ...createForm, username: e.target.value })}
                    required
                    minLength={3}
                    maxLength={100}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Email *</label>
                  <input
                    type="email"
                    className="form-input"
                    value={createForm.email}
                    onChange={(e) => setCreateForm({ ...createForm, email: e.target.value })}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Пароль *</label>
                  <input
                    type="password"
                    className="form-input"
                    value={createForm.password}
                    onChange={(e) => setCreateForm({ ...createForm, password: e.target.value })}
                    required
                    minLength={6}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Роль</label>
                  <select
                    className="form-input"
                    value={createForm.role || UserRole.USER}
                    onChange={(e) => setCreateForm({ ...createForm, role: e.target.value as UserRole })}
                  >
                    <option value={UserRole.USER}>Пользователь</option>
                    <option value={UserRole.ADMIN}>Администратор</option>
                  </select>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" onClick={() => setShowCreateModal(false)} className="btn btn-secondary">
                  Отмена
                </button>
                <button type="submit" className="btn btn-primary">
                  Создать
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Модальное окно редактирования */}
      {showEditModal && editingUser && (
        <div className="modal-overlay" onClick={() => setShowEditModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Редактировать пользователя</h3>
              <button
                onClick={() => setShowEditModal(false)}
                className="btn btn-sm btn-secondary"
              >
                ×
              </button>
            </div>
            <form onSubmit={handleUpdate}>
              <div className="modal-body">
                <div className="form-group">
                  <label className="form-label">Имя пользователя</label>
                  <input
                    type="text"
                    className="form-input"
                    value={editForm.username || ''}
                    onChange={(e) => setEditForm({ ...editForm, username: e.target.value })}
                    minLength={3}
                    maxLength={100}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Email</label>
                  <input
                    type="email"
                    className="form-input"
                    value={editForm.email || ''}
                    onChange={(e) => setEditForm({ ...editForm, email: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Новый пароль (оставьте пустым, чтобы не менять)</label>
                  <input
                    type="password"
                    className="form-input"
                    value={editForm.password || ''}
                    onChange={(e) => setEditForm({ ...editForm, password: e.target.value })}
                    minLength={6}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Роль</label>
                  <select
                    className="form-input"
                    value={editForm.role || UserRole.USER}
                    onChange={(e) => setEditForm({ ...editForm, role: e.target.value as UserRole })}
                  >
                    <option value={UserRole.USER}>Пользователь</option>
                    <option value={UserRole.ADMIN}>Администратор</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">
                    <input
                      type="checkbox"
                      checked={editForm.enabled !== undefined ? editForm.enabled : editingUser.enabled}
                      onChange={(e) => setEditForm({ ...editForm, enabled: e.target.checked })}
                    />
                    {' '}Активен
                  </label>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" onClick={() => setShowEditModal(false)} className="btn btn-secondary">
                  Отмена
                </button>
                <button type="submit" className="btn btn-primary">
                  Сохранить
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default UsersList;
