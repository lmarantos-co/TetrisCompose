package com.example.tetriscompose.Game

import androidx.compose.ui.graphics.Color

data class block(var x: Float, var y : Float, var width : Float, var height : Float, var dy : Float)

data class GameState(
    var tetrisShape : List<block?>?,
    var tetrisLine : List<block?>?,
    var tetrisShapeColor : Color
)