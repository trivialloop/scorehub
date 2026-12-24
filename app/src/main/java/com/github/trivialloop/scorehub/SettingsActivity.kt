package com.github.trivialloop.scorehub

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.Formatter
import android.view.MenuItem
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.github.trivialloop.scorehub.data.AppDatabase
import com.github.trivialloop.scorehub.data.backup.BackupFile
import com.github.trivialloop.scorehub.data.backup.BackupFiles
import com.github.trivialloop.scorehub.data.backup.BackupPrefs
import com.github.trivialloop.scorehub.data.backup.BackupRepository
import com.github.trivialloop.scorehub.databinding.ActivitySettingsBinding
import com.github.trivialloop.scorehub.ui.BackupMessages
import com.github.trivialloop.scorehub.utils.LocaleHelper
import com.github.trivialloop.scorehub.utils.ScoreSheetManager
import com.github.trivialloop.scorehub.utils.ScoreSheetPrefs
import com.github.trivialloop.scorehub.utils.ScreenHelper
import com.github.trivialloop.scorehub.utils.SupportedLanguages
import com.github.trivialloop.scorehub.utils.ThemeHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var backupRepo: BackupRepository
    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let { exportTo(it) }
        }
    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { importFrom(it) }
        }
    
    override fun attachBaseContext(newBase: Context) {
        val language = LocaleHelper.getPersistedLocale(newBase)
        super.attachBaseContext(LocaleHelper.setLocale(newBase, language))
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->

            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.appBarLayout.setPadding(
                0,
                systemBars.top,
                0,
                0
            )

            binding.root.setPadding(
                systemBars.left,
                0,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
        
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings)
        
        setupLanguageRow()
        setupThemeRow()
        setupKeepScreenOnRow()
        setupSheetLimitRow()
        refreshSheetsSize()

        backupRepo = BackupRepository(AppDatabase.getDatabase(this))
        binding.rowExportBackup.setOnClickListener {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            exportLauncher.launch("scorehub-backup-$date.json")
        }
        binding.rowImportBackup.setOnClickListener { importLauncher.launch(arrayOf("*/*")) }
    }
    
    private fun setupLanguageRow() {
        val languages = SupportedLanguages.ALL.map { getString(it.displayNameResId) }
        val currentLanguage = LocaleHelper.getPersistedLocale(this)
        val current = SupportedLanguages.indexOf(currentLanguage)
        binding.textLanguageValue.text = languages[current]

        binding.rowLanguage.setOnClickListener {
            showChoiceDialog(R.string.language, languages, current) { position ->
                LocaleHelper.setLocale(this, SupportedLanguages.ALL[position].code)
                restartApp()
            }
        }
    }

    private fun setupThemeRow() {
        val themes = listOf(ThemeHelper.THEME_SYSTEM, ThemeHelper.THEME_LIGHT, ThemeHelper.THEME_DARK)
        val labels = listOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        val current = themes.indexOf(ThemeHelper.getPersistedTheme(this)).coerceAtLeast(0)
        binding.textThemeValue.text = labels[current]

        binding.rowTheme.setOnClickListener {
            showChoiceDialog(R.string.theme, labels, current) { position ->
                // The activity is not recreated if the appearance does not change: refresh the value
                ThemeHelper.setTheme(this, themes[position])
                setupThemeRow()
            }
        }
    }

    private fun setupKeepScreenOnRow() {
        binding.switchKeepScreenOn.isChecked = ScreenHelper.isKeepScreenOn(this)
        binding.switchKeepScreenOn.setOnCheckedChangeListener { _, isChecked ->
            ScreenHelper.setKeepScreenOn(this, isChecked)
            // Apply immediately on this screen
            if (isChecked) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        binding.rowKeepScreenOn.setOnClickListener { binding.switchKeepScreenOn.toggle() }
    }

    private fun setupSheetLimitRow() {
        val labels = ScoreSheetPrefs.LIMITS.map { ScoreSheetPrefs.label(this, it) }
        val current = ScoreSheetPrefs.indexOf(ScoreSheetPrefs.getLimit(this))
        binding.textSheetLimitValue.text = labels[current]

        binding.rowSheetLimit.setOnClickListener {
            showChoiceDialog(R.string.score_sheets_setting_title, labels, current) { position ->
                ScoreSheetPrefs.setLimit(this, ScoreSheetPrefs.LIMITS[position])
                setupSheetLimitRow()
            }
        }
    }

    /** Single choice list with radio buttons: picking an item applies it and closes the dialog. */
    private fun showChoiceDialog(titleResId: Int, labels: List<String>, checked: Int, onPicked: (Int) -> Unit) {
        MaterialAlertDialogBuilder(this)
            .setTitle(titleResId)
            .setSingleChoiceItems(labels.toTypedArray(), checked) { dialog, position ->
                dialog.dismiss()
                if (position != checked) onPicked(position)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun refreshSheetsSize() {
        lifecycleScope.launch {
            val bytes = withContext(Dispatchers.IO) { ScoreSheetManager.totalBytes(applicationContext) }
            binding.textSheetsSize.text = Formatter.formatShortFileSize(this@SettingsActivity, bytes)
        }
    }

    // ─── Backup ───────────────────────────────────────────────────────────────

    private fun exportTo(uri: Uri) {
        lifecycleScope.launch {
            try {
                val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
                BackupFiles.write(contentResolver, uri, backupRepo.exportToJson(version))
                Toast.makeText(this@SettingsActivity, R.string.backup_export_success, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@SettingsActivity,
                    getString(R.string.backup_export_error, e.message ?: e.javaClass.simpleName),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun importFrom(uri: Uri) {
        lifecycleScope.launch {
            try {
                val text = BackupFiles.read(contentResolver, uri)
                val backup = withContext(Dispatchers.Default) { backupRepo.parseAndCheck(text) }
                if (backupRepo.isDatabaseEmpty()) {
                    // Nothing to lose: import directly, uuids are kept
                    overwriteWith(backup)
                } else {
                    showImportChoice(uri, backup)
                }
            } catch (e: Exception) {
                Toast.makeText(this@SettingsActivity, BackupMessages.of(this@SettingsActivity, e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showImportChoice(uri: Uri, backup: BackupFile) {
        AlertDialog.Builder(this)
            .setTitle(R.string.backup_import_choice_title)
            .setMessage(R.string.backup_import_choice_message)
            .setPositiveButton(R.string.backup_merge) { _, _ ->
                startActivity(Intent(this, BackupImportActivity::class.java).apply {
                    data = uri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            }
            .setNegativeButton(R.string.backup_overwrite) { _, _ -> confirmOverwrite(backup) }
            .setNeutralButton(R.string.cancel, null)
            .show()
    }

    private fun confirmOverwrite(backup: BackupFile) {
        AlertDialog.Builder(this)
            .setTitle(R.string.backup_overwrite_confirm_title)
            .setMessage(R.string.backup_overwrite_confirm_message)
            .setPositiveButton(R.string.backup_overwrite) { _, _ -> overwriteWith(backup) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun overwriteWith(backup: BackupFile) {
        lifecycleScope.launch {
            try {
                backupRepo.overwrite(backup)
                BackupPrefs.resetPlayerOrders(this@SettingsActivity)
                val games = backup.games.distinctBy { it.gameType to it.playedAt }.size
                Toast.makeText(
                    this@SettingsActivity,
                    getString(R.string.backup_import_done, backup.players.size, games),
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(this@SettingsActivity, BackupMessages.of(this@SettingsActivity, e), Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun restartApp() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
