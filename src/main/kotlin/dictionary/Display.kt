package dictionary

import dictionary.Display.state
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.launch
import java.awt.BorderLayout
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.JTextField

@OptIn(FlowPreview::class)
object Display {

    private var querise = MutableSharedFlow<String>()
    //val state = MutableSharedFlow<ScreenState>(1, 0, BufferOverflow.DROP_OLDEST)
    val state = MutableStateFlow<ScreenState>(ScreenState.Initial)

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val repository = Repository

    private val enterWordLabel = JLabel("Enter word:")
    private val searchField = JTextField(20).apply {
        addKeyListener(object : KeyAdapter() {
            override fun keyReleased(e: KeyEvent?) {
                loadDefinitions()
            }
        })
    }
    private val searchButton = JButton("Search").apply {
        addActionListener { click ->
            loadDefinitions()
        }
    }

    private val resultArea = JTextArea(25,50).apply {
        isEditable = false
        lineWrap = true
        wrapStyleWord = true
    }
    private val topPanel = JPanel().apply {
        add(enterWordLabel)
        add(searchField)
        add(searchButton)
    }
    private val mainFrame = JFrame("Dictionary App").apply {
        layout = BorderLayout()
        add(topPanel, BorderLayout.NORTH)
        add(JScrollPane(resultArea), BorderLayout.CENTER)
        pack()
        isResizable = false
    }

    private fun loadDefinitions() {
        scope.launch {
            querise.emit(searchField.text.trim())
        }

    }

    fun show() {
        mainFrame.isVisible = true
    }

    init {
        querise.onEach {
                state.emit(ScreenState.Loading)
            }.debounce(500)
            .map {
                if (it.isEmpty()) {
                    state.emit(ScreenState.Initial)
                } else {
                    val result = repository.loadDefinition(it)
                    if (result.isEmpty()) {
                        state.emit(ScreenState.NotFound)
                    } else {
                        state.emit(ScreenState.DefinitionsLoaded(result))
                    }
                }
            }
            .retry { println(it)
                state.emit(ScreenState.Error)
                true
            }
            .launchIn(scope)

        state.onEach {
            when(it) {
                is ScreenState.DefinitionsLoaded -> {
                    resultArea.text = it.definitions.joinToString("\n\n")
                    searchButton.isEnabled = true
                }
                ScreenState.Initial -> {
                    resultArea.text = ""
                    searchButton.isEnabled = false
                }
                ScreenState.Loading -> {
                    resultArea.text = "Loadng..."
                    searchButton.isEnabled = false
                }
                ScreenState.NotFound -> {
                    resultArea.text = "Not Found"
                    searchButton.isEnabled = true
                }
                ScreenState.Error -> {
                    resultArea.text = "Something wrong"
                    searchButton.isEnabled = true
                }
            }
        }.launchIn(scope)
    }
}

fun main() {
    Display.show()
    CoroutineScope(Dispatchers.IO).launch {
        delay(10_000)
        println("Second subscriber")
        Display.state
            .collect {
            println(it)
        }
    }
}