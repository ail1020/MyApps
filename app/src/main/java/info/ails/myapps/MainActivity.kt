package info.ails.myapps

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import android.view.View

class MainActivity : AppCompatActivity() {

    private val viewModel: AppsViewModel by viewModels()
    private val adapter = AppAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById(R.id.toolbar))

        val appBar = findViewById<View>(R.id.appBarLayout)
        val list = findViewById<RecyclerView>(R.id.recyclerView)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            // Status bar height goes into the app bar, so its black background
            // extends behind the status bar
            appBar.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            // Navigation bar height goes into the list so the last card can scroll clear of it
            list.updatePadding(left = bars.left, right = bars.right, bottom = bars.bottom)
            insets
        }

        findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        viewModel.apps.observe(this) { list ->
            adapter.updateData(list)
            supportActionBar?.title = "MyApps (${list.size})"
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.sort_by_name -> { viewModel.sortBy(SortKey.NAME); true }
        R.id.sort_by_date -> { viewModel.sortBy(SortKey.DATE); true }
        R.id.toggle_system -> { viewModel.toggleSystem(); true }
        else -> super.onOptionsItemSelected(item)
    }
}