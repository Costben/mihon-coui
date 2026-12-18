package eu.kanade.tachiyomi.ui.base.activity

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import eu.kanade.domain.ui.model.setAppCompatDelegateThemeMode
import eu.kanade.tachiyomi.ui.base.delegate.SecureActivityDelegate
import eu.kanade.tachiyomi.ui.base.delegate.SecureActivityDelegateImpl
import eu.kanade.tachiyomi.ui.base.delegate.ThemingDelegate
import eu.kanade.tachiyomi.ui.base.delegate.ThemingDelegateImpl
import eu.kanade.tachiyomi.util.system.prepareTabletUiContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import mihon.app.di.appGraph

open class BaseActivity :
    AppCompatActivity(),
    SecureActivityDelegate by SecureActivityDelegateImpl(),
    ThemingDelegate by ThemingDelegateImpl() {

    override fun attachBaseContext(newBase: Context) {
        val uiPreferences = newBase.appGraph.uiPreferences
        super.attachBaseContext(newBase.prepareTabletUiContext(uiPreferences))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyAppTheme(this)
        super.onCreate(savedInstanceState)

        val uiPreferences = appGraph.uiPreferences
        uiPreferences.themeMode.changes()
            .onEach(::setAppCompatDelegateThemeMode)
            .launchIn(lifecycleScope)
        combine(uiPreferences.appTheme.changes(), uiPreferences.themeDarkAmoled.changes(), ::Pair)
            .distinctUntilChanged()
            .drop(1)
            .onEach { ActivityCompat.recreate(this) }
            .launchIn(lifecycleScope)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // ColorOS 17's ViewRootImpl.setView sets PRIVATE_FLAG_APP_PROGRESS_GENERATION_ALLOWED
        // (0x80) on DecorView without dispatching MotionEvents to WindowOnBackInvokedDispatcher,
        // which causes SystemUI's BackAnimationController to withhold onBackProgressed updates.
        // Re-applying PhoneWindow's LayoutParams after attach clears that private bit in WMS.
        window.decorView.post {
            if (!isDestroyed && window.decorView.isAttachedToWindow) {
                windowManager.updateViewLayout(window.decorView, window.attributes)
            }
        }
    }
}
