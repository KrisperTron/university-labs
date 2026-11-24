package main

import (
	"fmt"
	"image/color"
	"log"
	"math"

	"github.com/hajimehoshi/ebiten/v2"
	"github.com/hajimehoshi/ebiten/v2/ebitenutil"
	"github.com/hajimehoshi/ebiten/v2/vector"
)

type Point3D struct {
	X, Y, Z float64
}

// Matrix4x4 представляет матрицу преобразований 4x4
type Matrix4x4 [4][4]float64

// IdentityMatrix возвращает единичную матрицу
func IdentityMatrix() Matrix4x4 {
	return Matrix4x4{
		{1, 0, 0, 0},
		{0, 1, 0, 0},
		{0, 0, 1, 0},
		{0, 0, 0, 1},
	}
}

// Mul перемножает две матрицы 4x4: res = a * b
func (a Matrix4x4) Mul(b Matrix4x4) Matrix4x4 {
	var res Matrix4x4
	for i := 0; i < 4; i++ {
		for j := 0; j < 4; j++ {
			for k := 0; k < 4; k++ {
				res[i][j] += a[i][k] * b[k][j]
			}
		}
	}
	return res
}

// MulPoint умножает матрицу 4x4 на вектор в однородных координатах [x, y, z, 1]^T
func (m Matrix4x4) MulPoint(p Point3D) Point3D {
	x := m[0][0]*p.X + m[0][1]*p.Y + m[0][2]*p.Z + m[0][3]
	y := m[1][0]*p.X + m[1][1]*p.Y + m[1][2]*p.Z + m[1][3]
	z := m[2][0]*p.X + m[2][1]*p.Y + m[2][2]*p.Z + m[2][3]
	w := m[3][0]*p.X + m[3][1]*p.Y + m[3][2]*p.Z + m[3][3]

	// Нормализация по W (перспективное деление в однородных координатах)
	if w != 0 && w != 1 {
		x /= w
		y /= w
		z /= w
	}
	return Point3D{X: x, Y: y, Z: z}
}

// --- Матрицы аффинных преобразований ---

func ScaleMatrix(s float64) Matrix4x4 {
	m := IdentityMatrix()
	m[0][0] = s
	m[1][1] = s
	m[2][2] = s
	return m
}

func TranslationMatrix(tx, ty, tz float64) Matrix4x4 {
	m := IdentityMatrix()
	m[0][3] = tx
	m[1][3] = ty
	m[2][3] = tz
	return m
}

func RotateXMatrix(angle float64) Matrix4x4 {
	m := IdentityMatrix()
	c, s := math.Cos(angle), math.Sin(angle)
	m[1][1] = c
	m[1][2] = -s
	m[2][1] = s
	m[2][2] = c
	return m
}

func RotateYMatrix(angle float64) Matrix4x4 {
	m := IdentityMatrix()
	c, s := math.Cos(angle), math.Sin(angle)
	m[0][0] = c
	m[0][2] = s
	m[2][0] = -s
	m[2][2] = c
	return m
}

func RotateZMatrix(angle float64) Matrix4x4 {
	m := IdentityMatrix()
	c, s := math.Cos(angle), math.Sin(angle)
	m[0][0] = c
	m[0][1] = -s
	m[1][0] = s
	m[1][1] = c
	return m
}

// --- Матрица проецирования ---

// обнуляет координату Z (ортогональное проецирование на плоскость Z=0)
func OrthoProjectionMatrix() Matrix4x4 {
	m := IdentityMatrix()
	m[2][2] = 0
	return m
}

// Итоговая матрица проецирования (B x A) * P_орт
func AxonometricProjectionMatrix(alpha, beta float64) Matrix4x4 {
	ca, sa := math.Cos(alpha), math.Sin(alpha)
	cb, sb := math.Cos(beta), math.Sin(beta)

	return Matrix4x4{
		{ca, sa, 0, 0},
		{-sa * cb, ca * cb, 0, 0}, // Z занулен проекцией
		{sa * sb, -ca * sb, 0, 0}, // Z занулен проекцией
		{0, 0, 0, 1},
	}
}

// --- Экранная матрица  ---

// ScreenMatrix переносит начало координат (0, 0) в центр экрана (cx, cy)
func ScreenMatrix(cx, cy float64) Matrix4x4 {
	m := IdentityMatrix()
	m[0][3] = cx
	m[1][3] = cy
	return m
}

type Game struct {
	grid       [][]Point3D
	tx, ty, tz float64
	scale      float64
	rx, ry, rz float64
	mat        Matrix4x4 // Результирующая матрица конвейера
}

func NewGame() *Game {
	g := &Game{
		scale: 1.0,
		rx:    1.1,
		rz:    0.3,
	}

	R, H := 100.0, 240.0
	stepsK, stepsA := 12, 24

	for i := 0; i <= stepsK; i++ {
		k := -0.5 + float64(i)/float64(stepsK)
		var row []Point3D
		for j := 0; j < stepsA; j++ {
			a := 2 * math.Pi * float64(j) / float64(stepsA)
			row = append(row, Point3D{
				X: R * math.Sin(a),
				Y: R * math.Cos(a),
				Z: H * k,
			})
		}
		g.grid = append(g.grid, row)
	}
	return g
}

// Вывод полигона: принимает точки с уже готовыми экранными координатами
func drawPolygon(screen *ebiten.Image, pts ...Point3D) {
	col := color.RGBA{30, 30, 30, 255}

	for i := 0; i < len(pts); i++ {
		p1 := pts[i]
		p2 := pts[(i+1)%len(pts)]
		vector.StrokeLine(screen, float32(p1.X), float32(p1.Y), float32(p2.X), float32(p2.Y), 1, col, true)
	}
}

func (g *Game) Update() error {
	if ebiten.IsKeyPressed(ebiten.KeyA) {
		g.tx -= 4
	}
	if ebiten.IsKeyPressed(ebiten.KeyD) {
		g.tx += 4
	}
	if ebiten.IsKeyPressed(ebiten.KeyW) {
		g.ty -= 4
	}
	if ebiten.IsKeyPressed(ebiten.KeyS) {
		g.ty += 4
	}
	if ebiten.IsKeyPressed(ebiten.KeyQ) {
		g.tz -= 4
	}
	if ebiten.IsKeyPressed(ebiten.KeyE) {
		g.tz += 4
	}

	if ebiten.IsKeyPressed(ebiten.KeyUp) {
		g.rx -= 0.03
	}
	if ebiten.IsKeyPressed(ebiten.KeyDown) {
		g.rx += 0.03
	}
	if ebiten.IsKeyPressed(ebiten.KeyLeft) {
		g.ry -= 0.03
	}
	if ebiten.IsKeyPressed(ebiten.KeyRight) {
		g.ry += 0.03
	}
	if ebiten.IsKeyPressed(ebiten.KeyU) {
		g.rz -= 0.03
	}
	if ebiten.IsKeyPressed(ebiten.KeyO) {
		g.rz += 0.03
	}

	if ebiten.IsKeyPressed(ebiten.KeyEqual) {
		g.scale += 0.02
	}
	if ebiten.IsKeyPressed(ebiten.KeyMinus) && g.scale > 0.1 {
		g.scale -= 0.02
	}

	// Построение единой матрицы преобразования конвейера:
	// M = Screen * Ortho * Translation * RotateZ * RotateY * RotateX * Scale
	sMat := ScaleMatrix(g.scale)
	rxMat := RotateXMatrix(g.rx)
	ryMat := RotateYMatrix(g.ry)
	rzMat := RotateZMatrix(g.rz)
	tMat := TranslationMatrix(g.tx, g.ty, g.tz)
	projMat := OrthoProjectionMatrix()
	screenMat := ScreenMatrix(400, 300)

	g.mat = screenMat.Mul(projMat).Mul(tMat).Mul(rzMat).Mul(ryMat).Mul(rxMat).Mul(sMat)

	return nil
}

func (g *Game) Draw(screen *ebiten.Image) {
	screen.Fill(color.White)

	rows := len(g.grid)
	cols := len(g.grid[0])

	for i := 0; i < rows-1; i++ {
		for j := 0; j < cols; j++ {
			nextJ := (j + 1) % cols

			// Прямое преобразование: локальная 3D точка -> пиксель на экране
			p0 := g.mat.MulPoint(g.grid[i][j])
			p1 := g.mat.MulPoint(g.grid[i][nextJ])
			p2 := g.mat.MulPoint(g.grid[i+1][nextJ])
			p3 := g.mat.MulPoint(g.grid[i+1][j])

			drawPolygon(screen, p0, p1, p2, p3)

			// Вывод точек без ручных математических сдвигов (+400, +300)
			vector.DrawFilledCircle(screen, float32(p0.X), float32(p0.Y), 1.5, color.RGBA{200, 0, 0, 255}, true)
			if i == rows-2 {
				vector.DrawFilledCircle(screen, float32(p3.X), float32(p3.Y), 1.5, color.RGBA{200, 0, 0, 255}, true)
			}
		}
	}

	vector.DrawFilledRect(screen, 0, 0, 800, 28, color.RGBA{30, 30, 30, 255}, false)
	ebitenutil.DebugPrintAt(screen, fmt.Sprintf("Move WASD(XY)/QE(Z) | T: (%.0f, %.0f, %.0f) | Rotate: Arrows, U/O | Scale: +/-", g.tx, g.ty, g.tz), 10, 6)
}

func (g *Game) Layout(w, h int) (int, int) { return 800, 600 }

func main() {
	ebiten.SetWindowSize(800, 600)
	ebiten.SetWindowTitle("6201-090301D, Бояков Алексей")
	if err := ebiten.RunGame(NewGame()); err != nil {
		log.Fatal(err)
	}
}
