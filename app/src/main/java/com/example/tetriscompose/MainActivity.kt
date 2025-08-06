package com.example.tetriscompose

import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tetriscompose.Game.GameState
import com.example.tetriscompose.Game.block
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
                    TetrisGame()
                }
            }
        }

@Composable
fun TetrisGame() {
    val screenWidth = remember { mutableStateOf(800f) }
    val screenHeight = remember { mutableStateOf(1200f) }

    var gameScore = remember {
        mutableStateOf<Int>(0)
    }

    var isMovingLeft = remember {
        mutableStateOf<Boolean>(false)
    }

    var isMovingRight = remember {
        mutableStateOf<Boolean>(false)
    }

    var isMovingDown = remember {
        mutableStateOf<Boolean>(false)
    }

    var updateTetrisShape = remember {
        mutableStateOf<Boolean>(false)
    }

    var lineColapsesY = remember {
        mutableStateOf<Float>(0f)
    }

    var lineColapses = remember {
        mutableStateOf<Boolean>(false)
    }

    var shapeInvinsible = remember {
        mutableStateOf<Boolean>(false)
    }

    var tetrisShape = randomTetrisShape(screenWidth.value, screenHeight.value)
    val gameState = remember {
        mutableStateOf(
            GameState(
                tetrisShape = tetrisShape,
                tetrisLine = null,
                tetrisShapeColor = Color.Gray
            )
        )
    }


    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis {
                val shape = gameState.value.tetrisShape ?: return@withFrameMillis
                val line = gameState.value.tetrisLine ?: emptyList()

                var movementHalted = false
                var newLine = line.toMutableList()
                var overLappingBlocksDownPressed = ArrayList<block?>()
                // 🔹 Detect collision with existing blocks
                var overlappingBlocks = shape.filter { shapeBlock ->
                    line.any { lineBlock ->
                        (shapeBlock!!.x == lineBlock!!.x) &&
                                (shapeBlock.y + shapeBlock.dy >= lineBlock.y) // Check exact collision
                    }
                }

//                if (isMovingDown.value)
//                {
//                    overLappingBlocksDownPressed = shape.filter { shapeBlock ->
//                        line.any { lineBlock ->
//                            (shapeBlock!!.x == lineBlock!!.x) &&
//                                    (shapeBlock.y + 2 * shapeBlock.dy == lineBlock.y) // Check exact collision
//                        }
//                    } as ArrayList<block?>
//                }

                if ((overlappingBlocks.isNotEmpty() && shapeInvinsible.value == false))
                {
                    Log.d("TETRIS", "Shape hit another block!")

                    movementHalted = true

                    // ✅ FIX: Keep last valid position (do NOT add dy)
                    val lockedShape = shape.map { block ->
                        block!!.copy( dy = 0f) // Keep `y`, don't add `dy`
                    }

                    newLine.addAll(lockedShape)
                    gameState.value = gameState.value.copy(tetrisLine = newLine)
                    checkTetrisLineForCompletion(gameState , lineColapsesY , lineColapses, gameScore)
                    // Generate new shape
                    updateTetrisShape.value = true
                }

                // 🔹 Detect bottom collision
                var bottomCollisionDownPressed : Boolean = false
                var bottomCollision = shape.any { it!!.y + it!!.dy >= screenHeight.value }
//                if (isMovingDown.value)
//                    bottomCollisionDownPressed = shape.any { it!!.y + 2* it.dy >= screenHeight.value }
                if (bottomCollision)
                {
                    Log.d("TETRIS", "Shape hit the bottom!")

                    movementHalted = true


                    // ✅ FIX: Prevent moving further down before merging
                    var lockedShape = shape.map { block ->
                        block!!.copy( dy = 0f) // Keep last position
                    }
                    if (shapeInvinsible.value)
                    {
                        lockedShape = lockedShape.filter {
                            block ->
                            !line.contains(block)
                        }
                    }
                    newLine.addAll(lockedShape)
                    gameState.value = gameState.value.copy(tetrisLine = newLine)
                    //stop the invinsibility
                    if (shapeInvinsible.value)
                        shapeInvinsible.value = false
                    checkTetrisLineForCompletion(gameState , lineColapsesY , lineColapses, gameScore)

                    // Generate new shape
                    updateTetrisShape.value = true
                }

                // 🔹 Move shape down normally if no collision
                if (!movementHalted) {
                    if ((isMovingLeft.value == false) && (isMovingRight.value == false))
                    {
                        if (isMovingDown.value)
                        {
                            //can move downward by 2dy
                            var notAbleToMoveDownWard : Boolean = false
                            notAbleToMoveDownWard = shape.any { it!!.y + 2*it!!.dy >= screenHeight.value}

                            if (!notAbleToMoveDownWard)
                            {
                                gameState.value = gameState.value.copy(
                                    tetrisShape = shape.map { block ->
                                        block!!.copy(y = block.y + block.dy * 2)
                                    }
                                )
                                Log.d("TETRIS", "Moving shape down speedily...")
                            }

                        }
                        else
                        {
                            gameState.value = gameState.value.copy(
                                tetrisShape = shape.map { block ->
                                    block!!.copy(y = block.y + block.dy)
                                }
                            )
                            Log.d("TETRIS", "Moving shape down...")
                        }
                    }
                    if (isMovingLeft.value)
                    {
                        var boxColidesLeft = shape.any { it!!.x - it.dy <= 0f}
                        var bottomCollision = shape.any { it!!.y == screenHeight.value }
                        if (!boxColidesLeft)
                        {
                            if (bottomCollision)
                            {
                                gameState.value = gameState.value.copy(
                                    tetrisShape = shape.map { block ->
                                        block!!.copy(x = if (block.x - block.dy >= 50f) block.x - block.dy else block.x,y = block.y)
                                    }
                                )
                                Log.d("TETRIS", "Moving shape left...")
                            }
                            else
                            {
                                gameState.value = gameState.value.copy(
                                    tetrisShape = shape.map { block ->
                                        block!!.copy(x = if (block.x - block.dy >= 50f) block.x - block.dy else block.x,y = block.y + block.dy)
                                    }
                                )
                                Log.d("TETRIS", "Moving shape left...")
                            }

                        }
                    }
                    if (isMovingRight.value)
                    {
                        var boxColidesRight = shape.any { it!!.x + it!!.dy >= screenWidth.value}
                        var bottomCollision = shape.any { it!!.y == screenHeight.value }
                        if (!boxColidesRight)
                        {
                            if (bottomCollision)
                            {
                                gameState.value = gameState.value.copy(
                                    tetrisShape = shape.map { block ->
                                        block!!.copy(x = if (block.x + block.dy <= screenWidth.value) block.x + block.dy else block.x,y = block.y)
                                    }
                                )
                                Log.d("TETRIS", "Moving shape right...")
                            }
                            else
                            {
                                gameState.value = gameState.value.copy(
                                    tetrisShape = shape.map { block ->
                                        block!!.copy(x = if (block.x + block.dy <= screenWidth.value) block.x + block.dy else block.x,y = block.y + block.dy)
                                    }
                                )
                                Log.d("TETRIS", "Moving shape right...")
                            }
                        }
                    }
                }
            }
            delay(500) // 60 FPS
        }
    }

// 🔹 Handle new shape generation
    if (updateTetrisShape.value) {
        gameState.value.tetrisShapeColor = randomColor()
        gameState.value.tetrisShape = randomTetrisShape(screenWidth.value, screenHeight.value)
        updateTetrisShape.value = false
    }



    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable {
                gameState.value = gameState.value.copy(
                    tetrisShape = rotateShape(gameState.value.tetrisShape!! , blockWidth = screenWidth.value / 16)
                )
            }
    ) {
        renderTetrisUi(gameState, isMovingLeft, isMovingRight , isMovingDown , lineColapsesY , lineColapses, gameScore, shapeInvinsible)
    }
}
fun checkTetrisLineForCompletion(
    gameState: MutableState<GameState>,
    lineCollapsesY: MutableState<Float>,
    lineCollapses: MutableState<Boolean>,
    gameScore: MutableState<Int>) {
    val allDiffYsOfLine = gameState.value.tetrisLine!!
        .mapNotNull { it?.y }
        .distinct()


    for (y in allDiffYsOfLine) {
        val numOfBlocksOnY = gameState.value.tetrisLine!!.count { it!!.y == y }

        if (numOfBlocksOnY == 15) {
            // Increase score
            gameScore.value += 1000
            //make next shape invinsible
            // Mark the line for collapse animation
            lineCollapsesY.value = y
            lineCollapses.value = true

        }
    }
}


fun rotateShape(shape: List<block?>, blockWidth: Float): List<block?> {
    if (shape.isEmpty()) return shape

    val centerX = shape.map { it!!.x }.average().toFloat()
    val centerY = shape.map { it!!.y }.average().toFloat()

    var constraintWidth : Boolean = false
    var constraintHeight : Boolean = false
    for (block in shape)
    {
        val newX = centerX + (block!!.y - centerY)
        val newY = centerY - (block!!.x - centerX)

        // Snap new coordinates to the block grid
        val snappedX = (newX / blockWidth).roundToInt() * blockWidth
        val snappedY = (newY / blockWidth).roundToInt() * blockWidth
        //check if the shape exceeds left or right of the screen
        if ((snappedX < 0) && (snappedX > 800))
            constraintWidth = true
        if (snappedY > 1200)
            constraintHeight = true
    }
    if  ((!constraintWidth) && (!constraintHeight))
    {
        return shape.map { block ->
            val newX = centerX + (block!!.y - centerY)
            val newY = centerY - (block!!.x - centerX)

            // Snap new coordinates to the block grid
            val snappedX = (newX / blockWidth).roundToInt() * blockWidth
            val snappedY = (newY / blockWidth).roundToInt() * blockWidth
            block.copy(x = snappedX, y = snappedY)
        }
    }
    return shape
}



@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun renderTetrisUi(
    gameState: MutableState<GameState>,
    isMovingLeft: MutableState<Boolean>,
    isMovingRight: MutableState<Boolean>,
    isMovingDown: MutableState<Boolean>,
    lineCollapsesY: MutableState<Float>,
    lineCollapses: MutableState<Boolean>,
    gameScore: MutableState<Int>,
    shapeInvinsible : MutableState<Boolean>
) {
    val blockHeight: Float by animateFloatAsState(
        targetValue = if (lineCollapses.value) 0f else (800 / 16).toFloat(),
        animationSpec = tween(durationMillis = 500)
    )

    val infiniteTransition = rememberInfiniteTransition()

    val opacity by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing), // Blink speed
            repeatMode = RepeatMode.Reverse
        )
    )

    val collapsingLine = gameState.value.tetrisLine?.find { it?.y == lineCollapsesY.value }
    lineCollapses.value = collapsingLine != null

    val density = LocalDensity.current

    LaunchedEffect(blockHeight) {
        if (blockHeight == 0f) {
            gameState.value = gameState.value.copy(
                tetrisLine = gameState.value.tetrisLine?.filterNot { it?.y == lineCollapsesY.value }
            )
            if (lineCollapses.value)
                shapeInvinsible.value = true
            val newTetrisLine = gameState.value.tetrisLine!!
//                .filterNot { it!!.y == y }
                .map { block ->
                    // Move blocks above y down
                    if (block!!.y < lineCollapsesY.value) {
                        block.copy(y = block.y + block.height)
                    } else {
                        block
                    }
                }

            gameState.value = gameState.value.copy(tetrisLine = newTetrisLine)
            lineCollapses.value = false
            lineCollapsesY.value = -blockHeight

        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Score at the top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Score: ${gameScore.value}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Game canvas takes most of the available space
        Box(
            modifier = Modifier
                .weight(1f)
                .width(with(density) { 800.toDp() })
                .height(with(density) { 1200.toDp() })
                .background(Color.White)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                gameState.value.tetrisLine?.forEach {
                    drawRect(
                        color = Color.Gray,
                        topLeft = Offset(it!!.x, it.y),
                        size = Size(it.width, if(it.y == lineCollapsesY.value) blockHeight else it.height)
                    )


                    // Draw the border
                    drawRect(
                        color = Color.Black, // Border color
                        topLeft = Offset(it.x, it.y),
                        size = Size(it.width, if (it.y == lineCollapsesY.value) blockHeight else it.height),
                        style = Stroke(width = 2f) // Border width
                    )
                }

                val shape = gameState.value.tetrisShape
                if (shape != null) {
                    Log.d("shape", "Rendering shape at: ${shape.map { it!!.y }}")
                    shape.forEach {
                        val currentOpacity = if (shapeInvinsible.value) opacity else 1f // Apply blinking only when invincible

                        drawRect(
                            color = gameState.value.tetrisShapeColor.copy(alpha = currentOpacity),
                            topLeft = Offset(it!!.x, it!!.y),
                            size = Size(it.width, it.height),
                        )

                        // Draw the border
                        drawRect(
                            color = Color.Black, // Border color
                            topLeft = Offset(it.x, it.y),
                            size = Size(it.width, it.height),
                            style = Stroke(width = 4f) // Border width
                        )
                    }
                }
            }
        }

        // Controls at the bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(Color.LightGray),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInteropFilter { event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                isMovingLeft.value = true
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                isMovingLeft.value = false
                                true
                            }
                            else -> false
                        }
                    },
                onClick = { }
            ) {
                Text("Left")
            }

            Button(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInteropFilter { event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                isMovingDown.value = true
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                isMovingDown.value = false
                                true
                            }
                            else -> false
                        }
                    },
                onClick = { }
            ) {
                Text("Down")
            }

            Button(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInteropFilter { event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                isMovingRight.value = true
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                isMovingRight.value = false
                                true
                            }
                            else -> false
                        }
                    },
                onClick = { }
            ) {
                Text("Right")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

    }
}



            @Composable
private fun randomTetrisShape(screenWidth : Float, screenHeight : Float) : List<block>
{
    var newTetrisBlocks = ArrayList<block>()
    for (i in 0..Random.nextInt(1 , 4))
    {
        var newShapeBlock = generateRandomBlock(screenWidth,screenHeight, newTetrisBlocks)
        newTetrisBlocks.add(newShapeBlock)
    }
    return newTetrisBlocks
}

private fun generateRandomBlock(screenWidth : Float, screenHeight: Float,  newTetrisBlocks : List<block>) : block
{
    var blockWidth : Float = screenWidth / 16
    var blockHeight : Float = blockWidth
    var x = checkTetrisBlockX(screenWidth , newTetrisBlocks)
    var newBlock = block(
        x = x,
        y = checkTetrisBlockY(x , screenWidth, newTetrisBlocks),
        width = blockWidth,
        height = blockHeight,
        dy = blockHeight
    )
    return newBlock
}

private fun checkTetrisBlockX(screenWidth : Float, newTetrisBlocks : List<block>) : Float
{
    var blockWidth : Float = screenWidth / 16
    var blockHeight : Float = blockWidth
    var tetrisBLockXCorrectlyPlaced : Boolean = false
    var newTetrisBlockX = (Random.nextInt(0 , 15) * blockWidth)
    var newTetrisSelectedBlockForX : block = block(0f, 0f , 0f ,0f, 0f)
    if (newTetrisBlocks.size == 0)
    {
        return newTetrisBlockX
    }
    else
    {
        while(!tetrisBLockXCorrectlyPlaced)
        {
            newTetrisBlockX = (Random.nextInt(0 , 15) * blockWidth)
            if (newTetrisBlocks.size == 1)
            {
                newTetrisSelectedBlockForX = newTetrisBlocks.get(0)
            }
            else
            {
                newTetrisSelectedBlockForX = newTetrisBlocks.get(Random.nextInt(0 , newTetrisBlocks.size -1))
            }
            var randomLeftToRight  = Random.nextInt(0 , 3)
            when (randomLeftToRight)
            {
                0 ->
                {
                    //try to place the new block left of the selected block
                    var adjacendBlockExists = newTetrisBlocks.any {
                        it.x == newTetrisSelectedBlockForX.x - newTetrisSelectedBlockForX.width
                    }
//                    if (adjacendBlockExists)
//                    {
//                        tetrisBLockXCorrectlyPlaced = false
//                    }
//                    else
//                    {
                        newTetrisBlockX = newTetrisSelectedBlockForX.x - newTetrisSelectedBlockForX.width
                        tetrisBLockXCorrectlyPlaced = true
//                    }
                }
                1 ->
                {
                    //try to place the new block right of the selected block
                    var adjacendBlockExists = newTetrisBlocks.any {
                        it.x == newTetrisSelectedBlockForX.x + newTetrisSelectedBlockForX.width
                    }
//                    if (adjacendBlockExists)
//                    {
//                        newTetrisBlockX = newTetrisSelectedBlockForX.x
//                        tetrisBLockXCorrectlyPlaced = true
//                    }
//                    else
//                    {
                        newTetrisBlockX = newTetrisSelectedBlockForX.x + newTetrisSelectedBlockForX.width
                        tetrisBLockXCorrectlyPlaced = true
//                    }
                }
                2 ->
                {
                    //try to place the new block on the same x as the selected block
                    var adjacendBlockExists = newTetrisBlocks.any {
                        it.x == newTetrisSelectedBlockForX.x
                    }
                    if (adjacendBlockExists)
                    {
                        newTetrisBlockX = newTetrisSelectedBlockForX.x
                        tetrisBLockXCorrectlyPlaced = true
                    }
                    else
                    {
                        newTetrisBlockX = newTetrisSelectedBlockForX.x
                        tetrisBLockXCorrectlyPlaced = true
                    }
                }
            }
        }
    }
    return newTetrisBlockX
}

private fun checkTetrisBlockY(newTetrisBlockX : Float, screenWidth : Float, newTetrisBlocks : List<block>) : Float
{
    var blockWidth : Float = screenWidth / 16
    var blockHeight : Float = blockWidth
    var tetrisBLockYCorrectlyPlaced : Boolean = false
    var newTetrisBlockY = (Random.nextInt(0 , 3) * blockWidth)
    //find all the blocks that exist in the same x point
    var allBlocksInSelectedX = newTetrisBlocks.filter { it.x ==  newTetrisBlockX}
    if (newTetrisBlocks.size == 0)
    {
        return 0f
    }
    else
    {
        var randomHeight : Int = Random.nextInt(0 , 1)
        if (allBlocksInSelectedX.size == 0)
            newTetrisBlockY = 0f
        else
            when (randomHeight)
            {
                0 ->
                {
                    newTetrisBlockY = allBlocksInSelectedX.last().y + blockHeight
                }
                1 ->
                {
                    if (!(allBlocksInSelectedX.first().y  == 0f))
                        newTetrisBlockY = allBlocksInSelectedX.first().y - blockHeight
                    else
                        newTetrisBlockY = 0f
                }
            }
    }
    return newTetrisBlockY
}

private fun randomColor() : Color
{
    var randomInt = Random.nextInt(0 , 7)
    var color = Color.Gray
    when (randomInt)
    {
        0 ->
        {
            return Color.Gray
        }
        1 ->
        {
            return Color.Cyan
        }
        2 ->
        {
            return Color.Red
        }
        3 ->
        {
            return Color.LightGray
        }
        4 ->
        {
            return Color.Blue
        }
        5 ->
        {
            return Color.DarkGray
        }
        6 ->
        {
            return Color.Green
        }
        7 ->
        {
            return Color.Magenta
        }
    }
    return color
}


