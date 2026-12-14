$(document).ready(function () {
    if ($('#profile').length > 0) {
        $.ajax({
            type: 'GET',
            url: '/users/me',
            dataType: 'json',
            beforeSend: function (xhr) {
                if (localStorage.token) {
                    xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.token);
                }
            },
            success: function (data) {
                $('#profile').text(data.fullName);
                $('#emailDisplay').text(data.email);
                $('#images').attr('src', data.images || '/images/avatar.svg');
            },
            error: function (xhr) {
                $('#feedback').html('<div class="alert alert-danger">Chưa đăng nhập hoặc token không hợp lệ (' + xhr.status + ').</div>');
                setTimeout(() => window.location.href = '/login', 1200);
            }
        });
    }

    $('#logout').click(function () {
        localStorage.clear();
        window.location.href = '/login';
    });

    $('#Login').click(function () {
        const basicInfo = JSON.stringify({
            email: $('#email').val(),
            password: $('#password').val()
        });
        $.ajax({
            type: 'POST',
            url: '/auth/login',
            dataType: 'json',
            contentType: 'application/json; charset=utf-8',
            data: basicInfo,
            success: function (data) {
                localStorage.token = data.token;
                window.location.href = '/user/profile';
            },
            error: function (xhr) {
                const msg = xhr.responseJSON?.description || 'Login Failed';
                $('#feedback').html('<div class="alert alert-danger">' + msg + '</div>');
            }
        });
    });
});
