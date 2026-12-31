package com.v2ray.ang.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.databinding.ActivityLogcatBinding
import com.v2ray.ang.extension.toast
import com.v2ray.ang.util.AngConfigManager
import java.net.URLDecoder

class UrlSchemeActivity : BaseActivity() {
    private lateinit var binding: ActivityLogcatBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLogcatBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        try {
            var handled = false
            intent.apply {
                if (action == Intent.ACTION_SEND) {
                    if ("text/plain" == type) {
                        intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                            val uri = Uri.parse(it)
                            if (uri.scheme?.startsWith(AppConfig.HTTPS_PROTOCOL) == true || uri.scheme?.startsWith(
                                    AppConfig.HTTP_PROTOCOL
                                ) == true
                            ) {
                                val name = uri.getQueryParameter("name") ?: "Subscription"
                                confirmImportSubscription(it, name)
                            } else {
                                confirmImportConfig(it)
                            }
                            handled = true
                        }
                    }
                } else if (action == Intent.ACTION_VIEW) {
                    when (data?.host) {
                        "install-config" -> {
                            val uri: Uri? = intent.data
                            val shareUrl: String = uri?.getQueryParameter("url")!!
                            confirmImportConfig(shareUrl)
                            handled = true
                        }

                        "install-sub" -> {
                            val uri: Uri? = intent.data
                            val url = uri?.getQueryParameter("url")!!
                            val name = uri.getQueryParameter("name") ?: "Subscription"
                            confirmImportSubscription(url, name)
                            handled = true
                        }

                        else -> {
                            toast(R.string.toast_failure)
                        }
                    }
                }

            }

            if (!handled) {
                goToMain()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            goToMain()
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    // Deep links and share intents can be triggered by any website or app,
    // so nothing is imported until the user confirms what will be added.
    private fun confirmImportSubscription(url: String, name: String) {
        val decodedUrl = try {
            URLDecoder.decode(url, "UTF-8")
        } catch (e: Exception) {
            url
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.import_confirm_title)
            .setMessage(getString(R.string.import_subscription_confirm, name, decodedUrl))
            .setPositiveButton(android.R.string.ok) { _, _ ->
                importSubscription(url, name)
                goToMain()
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> goToMain() }
            .setOnCancelListener { goToMain() }
            .show()
    }

    private fun confirmImportConfig(shareUrl: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.import_confirm_title)
            .setMessage(getString(R.string.import_config_confirm, configSummary(shareUrl)))
            .setPositiveButton(android.R.string.ok) { _, _ ->
                importConfig(shareUrl)
                goToMain()
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> goToMain() }
            .setOnCancelListener { goToMain() }
            .show()
    }

    // Scheme, destination and display name only; never the credentials
    // embedded in the link.
    private fun configSummary(shareUrl: String): String {
        val firstLine = shareUrl.lineSequence().firstOrNull()?.trim().orEmpty()
        val uri = try {
            Uri.parse(firstLine)
        } catch (e: Exception) {
            null
        }
        val scheme = uri?.scheme?.take(16) ?: "config"
        val host = uri?.host
        val destination = when {
            host.isNullOrEmpty() -> scheme
            (uri?.port ?: -1) > 0 -> "$scheme://$host:${uri?.port}"
            else -> "$scheme://$host"
        }
        val name = uri?.fragment?.let {
            try {
                URLDecoder.decode(it, "UTF-8")
            } catch (e: Exception) {
                it
            }
        }?.take(64)
        return if (name.isNullOrEmpty()) destination else "$destination\n$name"
    }

    private fun importSubscription(url: String, name: String) {
        val decodedUrl = URLDecoder.decode(url, "UTF-8")

        val check = AngConfigManager.importSubscription(name, decodedUrl)
        if (check) toast(R.string.import_subscription_success) else toast(R.string.import_subscription_failure)
    }

    private fun importConfig(shareUrl: String) {
        val count = AngConfigManager.importBatchConfig(shareUrl, "", false)
        if (count > 0) {
            toast(R.string.toast_success)
        } else {
            toast(R.string.toast_failure)
        }
    }
}
