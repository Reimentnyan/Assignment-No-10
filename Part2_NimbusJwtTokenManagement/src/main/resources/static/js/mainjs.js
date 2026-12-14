function showMsg(text, type = 'info') {
    $('#feedback').html('<div class="alert alert-' + type + ' py-2 mb-0">' + text + '</div>');
}

function updateTokenPreview() {
    const at = localStorage.accessToken || '';
    const rt = localStorage.refreshToken || '';
    $('#accessPreview').text(at ? at.substring(0, 48) + '...' : 'None');
    $('#refreshPreview').text(rt ? rt.substring(0, 48) + '...' : 'None');
}

function loadProfileAndTokens() {
    updateTokenPreview();
    $.ajax({
        type: 'GET',
        url: '/users/me',
        dataType: 'json',
        beforeSend: function (xhr) {
            if (localStorage.accessToken) {
                xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.accessToken);
            }
        },
        success: function (data) {
            $('#profile').text(data.fullName);
            $('#emailDisplay').text(data.email);
            $('#images').attr('src', data.images || '/images/avatar.svg');
            loadTokenTable();
        },
        error: function (xhr) {
            const msg = xhr.responseJSON?.description || 'Chưa đăng nhập hoặc token đã bị revoke.';
            showMsg(msg + ' (' + xhr.status + ')', 'danger');
            setTimeout(() => window.location.href = '/login', 1500);
        }
    });
}

function loadTokenTable() {
    $.ajax({
        type: 'GET',
        url: '/users/tokens',
        dataType: 'json',
        beforeSend: function (xhr) {
            xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.accessToken);
        },
        success: function (tokens) {
            const rows = tokens.map(t => `
                <tr>
                    <td>${t.id}</td>
                    <td><span class="badge ${t.tokenType === 'ACCESS' ? 'bg-primary' : 'bg-info text-dark'}">${t.tokenType}</span></td>
                    <td><code>${t.jti}</code></td>
                    <td>${t.revoked ? '<span class="badge bg-danger">REVOKED</span>' : '<span class="badge bg-success">ACTIVE</span>'}</td>
                    <td>${new Date(t.expiresAt).toLocaleString('vi-VN')}</td>
                </tr>`).join('');
            $('#tokenTableBody').html(rows);
        }
    });
}

$(document).ready(function () {
    if ($('#profile').length > 0) {
        loadProfileAndTokens();
    }

    $('#Login').click(function () {
        $.ajax({
            type: 'POST',
            url: '/auth/login',
            dataType: 'json',
            contentType: 'application/json; charset=utf-8',
            data: JSON.stringify({ email: $('#email').val(), password: $('#password').val() }),
            success: function (data) {
                localStorage.accessToken = data.token;
                localStorage.refreshToken = data.refreshToken;
                window.location.href = '/user/profile';
            },
            error: function (xhr) {
                showMsg(xhr.responseJSON?.description || 'Login failed', 'danger');
            }
        });
    });

    $('#btnRefresh').click(function () {
        $.ajax({
            type: 'POST',
            url: '/auth/refresh',
            dataType: 'json',
            contentType: 'application/json; charset=utf-8',
            data: JSON.stringify({ refreshToken: localStorage.refreshToken }),
            success: function (data) {
                localStorage.accessToken = data.token;
                localStorage.refreshToken = data.refreshToken;
                showMsg('Refreshed! Old tokens revoked and new Nimbus token pair issued.', 'success');
                loadProfileAndTokens();
            },
            error: function (xhr) {
                showMsg(xhr.responseJSON?.description || 'Refresh failed', 'danger');
            }
        });
    });

    $('#btnRevokeAll').click(function () {
        $.ajax({
            type: 'POST',
            url: '/auth/revoke-all',
            beforeSend: function (xhr) {
                xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.accessToken);
            },
            success: function () {
                localStorage.clear();
                window.location.href = '/login';
            }
        });
    });

    $('#logout').click(function () {
        $.ajax({
            type: 'POST',
            url: '/auth/revoke',
            contentType: 'application/json; charset=utf-8',
            beforeSend: function (xhr) {
                if (localStorage.accessToken) {
                    xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.accessToken);
                }
            },
            data: JSON.stringify({ refreshToken: localStorage.refreshToken }),
            complete: function () {
                localStorage.clear();
                window.location.href = '/login';
            }
        });
    });
});
