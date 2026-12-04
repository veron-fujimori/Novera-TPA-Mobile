package edu.bluejack24_2.novera.service

import android.util.Log
import edu.bluejack24_2.novera.BuildConfig
import edu.bluejack24_2.novera.utils.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

class SmtpEmailService {
    companion object {
        private const val SMTP_HOST = "smtp.gmail.com"
        private const val SMTP_PORT = "587"
        private val SMTP_USERNAME = BuildConfig.SMTP_USERNAME
        private val SMTP_PASSWORD by lazy {
            require(SMTP_USERNAME.isNotBlank() && BuildConfig.SMTP_PASSWORD.isNotBlank() && BuildConfig.SECRET_KEY.isNotBlank()) {
                "Configure the debug SMTP test account in local.properties"
            }
            CryptoUtils.decryptAesBase64(BuildConfig.SMTP_PASSWORD, BuildConfig.SECRET_KEY)
        }
        private const val SENDER_NAME = "Novera Support"
    }
    
    suspend fun sendOtpEmail(recipientEmail: String, otpCode: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val properties = Properties().apply {
                    put("mail.smtp.host", SMTP_HOST)
                    put("mail.smtp.port", SMTP_PORT)
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.starttls.required", "true")
                    put("mail.smtp.ssl.protocols", "TLSv1.2")
                }
                
                val session = Session.getInstance(properties, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(SMTP_USERNAME, SMTP_PASSWORD)
                    }
                })
                
                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(SMTP_USERNAME, SENDER_NAME))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                    subject = "Reset Password OTP - Novera"
                    
                    setContent(createOtpEmailTemplate(otpCode), "text/html; charset=utf-8")
                }
                
                Transport.send(message)
                
                Log.d("SmtpEmailService", "OTP email sent successfully to: $recipientEmail")
                Result.success(Unit)
                
            } catch (e: Exception) {
                Log.e("SmtpEmailService", "Failed to send OTP email to: $recipientEmail", e)

                
                Result.failure(e)
            }
        }
    }

    suspend fun sendPasswordResetConfirmation(recipientEmail: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("SmtpEmailService", "Sending password reset confirmation to: $recipientEmail")
                
                val properties = Properties().apply {
                    put("mail.smtp.host", SMTP_HOST)
                    put("mail.smtp.port", SMTP_PORT)
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.starttls.required", "true")
                    put("mail.smtp.ssl.protocols", "TLSv1.2")
                }
                
                val session = Session.getInstance(properties, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(SMTP_USERNAME, SMTP_PASSWORD)
                    }
                })
                
                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(SMTP_USERNAME, SENDER_NAME))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                    subject = "Password Reset Successful - Novera"
                    
                    setContent(createConfirmationEmailTemplate(), "text/html; charset=utf-8")
                }
                
                Transport.send(message)
                
                Log.d("SmtpEmailService", "Confirmation email sent successfully to: $recipientEmail")
                Result.success(Unit)
                
            } catch (e: Exception) {
                Log.e("SmtpEmailService", "Failed to send confirmation email to: $recipientEmail", e)
                Result.failure(e)
            }
        }
    }

    suspend fun sendRegistrationOtpEmail(recipientEmail: String, otpCode: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val properties = Properties().apply {
                    put("mail.smtp.host", SMTP_HOST)
                    put("mail.smtp.port", SMTP_PORT)
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.starttls.required", "true")
                    put("mail.smtp.ssl.protocols", "TLSv1.2")
                }
                
                val session = Session.getInstance(properties, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(SMTP_USERNAME, SMTP_PASSWORD)
                    }
                })
                
                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(SMTP_USERNAME, SENDER_NAME))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                    subject = "Registration Verification Code - Novera"
                    
                    setContent(createRegistrationOtpEmailTemplate(otpCode), "text/html; charset=utf-8")
                }
                
                Transport.send(message)
                
                Log.d("SmtpEmailService", "Registration OTP email sent successfully to: $recipientEmail")
                Result.success(Unit)
                
            } catch (e: Exception) {
                Log.e("SmtpEmailService", "Failed to send registration OTP email to: $recipientEmail", e)

                
                Result.failure(e)
            }
        }
    }

    private fun createRegistrationOtpEmailTemplate(otpCode: String): String {
        return """
        <html>
        <body style='font-family:sans-serif; max-width:400px; margin:24px auto; border:1px solid #eee; border-radius:8px; padding:24px; background:#fafafa;'>
            <h2 style='color:#333; text-align:center;'>Welcome to Novera!</h2>
            <p style='text-align:center;'>Please verify your email address to complete your registration:</p>
            <div style='font-size:32px; font-weight:bold; color:#2d2d2d; text-align:center; margin:24px 0;'>$otpCode</div>
            <p style='font-size:14px; color:#666; text-align:center;'>This verification code is valid for 5 minutes.<br>Enter this code in the Novera app to verify your email.</p>
        </body>
        </html>
        """.trimIndent()
    }

    private fun createOtpEmailTemplate(otpCode: String): String {
        return """
        <html>
        <body style='font-family:sans-serif; max-width:400px; margin:24px auto; border:1px solid #eee; border-radius:8px; padding:24px; background:#fafafa;'>
            <h2 style='color:#333; text-align:center;'>Password Reset OTP Code</h2>
            <p style='text-align:center;'>Enter the following code in the Novera app:</p>
            <div style='font-size:32px; font-weight:bold; color:#2d2d2d; text-align:center; margin:24px 0;'>$otpCode</div>
            <p style='font-size:14px; color:#666; text-align:center;'>This code is valid for 5 minutes.<br>Do not share this code with anyone.</p>
        </body>
        </html>
        """.trimIndent()
    }

    private fun createConfirmationEmailTemplate(): String {
        return """
        <html>
        <body style='font-family:sans-serif; max-width:400px; margin:24px auto; border:1px solid #eee; border-radius:8px; padding:24px; background:#fafafa;'>
            <h2 style='color:#333; text-align:center;'>Password Successfully Changed</h2>
            <div style='font-size:24px; color:#4CAF50; text-align:center; margin:24px 0;'>✓</div>
            <p style='text-align:center;'>Your Novera account password has been successfully reset.<br>Please login with your new password.</p>
        </body>
        </html>
        """.trimIndent()
    }
}
