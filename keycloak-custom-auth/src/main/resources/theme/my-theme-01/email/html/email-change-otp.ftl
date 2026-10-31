<#-- email/html/email-change-otp.ftl -->
<html>
<body>
    <p>Hello ${user.firstName!''},</p>
    <p>Your verification code is:</p>
    <h2 style="font-size: 32px; letter-spacing: 8px;">${otp}</h2>
    <p>This code is valid for a limited time. Please do not share it with anyone.</p>
</body>
</html>