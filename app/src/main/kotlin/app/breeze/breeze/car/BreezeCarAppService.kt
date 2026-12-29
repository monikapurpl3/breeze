package app.breeze.breeze.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import app.breeze.breeze.Breeze
import app.breeze.breeze.R
import app.breeze.breeze.Stage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Android Auto. A real car lists it only if the app was installed from Google
 * Play (its internal testing track is enough); "Unknown sources" does not
 * cover apps like this one. The Desktop Head Unit lists any build.
 */
class BreezeCarAppService : CarAppService() {
    /**
     * Anybody may ask, also a head unit that is not Google's, or there would
     * be no testing it without a car. What a bad one could do is to switch an
     * air conditioner.
     */
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession() = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = PowerScreen(carContext)
    }
}

/**
 * One unit at a time, and nothing but its switch, as large as a car draws
 * things: to be hit without reading. All else stays on the phone.
 */
class PowerScreen(car: CarContext) : Screen(car) {
    /** By its id: units come and go. */
    private var at: String? = Breeze.screen.value.seen

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = Breeze.shown(1)
            override fun onStop(owner: LifecycleOwner) = Breeze.shown(-1)
        })
        // Drawn again only for what is on it: a car counts how often that is.
        lifecycleScope.launch {
            Breeze.screen.map { s -> s.stage to s.units.map { listOf(it.id, it.name, it.power, it.online) } }.distinctUntilChanged().collect { invalidate() }
        }
    }

    override fun onGetTemplate(): Template {
        val s = Breeze.screen.value
        if (s.stage != Stage.Home) return message(R.string.car_not_paired)
        val unit = s.units.find { it.id == at } ?: s.units.firstOrNull() ?: return message(R.string.car_no_units)
        val on = unit.power
        val switch = GridItem.Builder()
            .setImage(CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_power)).setTint(if (on) CarColor.GREEN else CarColor.RED).build(), GridItem.IMAGE_TYPE_ICON)
            .setTitle(carContext.getString(if (on) R.string.car_state_on else R.string.car_state_off))
            .setText(carContext.getString(if (!unit.online) R.string.car_offline else if (on) R.string.car_tap_to_turn_off else R.string.car_tap_to_turn_on))
            .setOnClickListener { Breeze.control(unit.id, "power_state" to !on) }
            .build()
        return GridTemplate.Builder().setTitle(unit.name).setHeaderAction(Action.APP_ICON).setSingleList(ItemList.Builder().addItem(switch).build()).apply {
            if (s.units.size > 1) setActionStrip(ActionStrip.Builder().addAction(step(R.drawable.ic_car_prev, -1)).addAction(step(R.drawable.ic_car_next, 1)).build())
        }.build()
    }

    /** Round and round, so that one button is enough. */
    private fun step(icon: Int, by: Int) = Action.Builder().setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build()).setOnClickListener {
        val units = Breeze.screen.value.units
        if (units.isNotEmpty()) {
            at = units[(units.indexOfFirst { it.id == at }.coerceAtLeast(0) + by).mod(units.size)].id
            invalidate()
        }
    }.build()

    private fun message(text: Int): Template = MessageTemplate.Builder(carContext.getString(text)).setTitle(carContext.getString(R.string.car_title)).setHeaderAction(Action.APP_ICON).build()
}
