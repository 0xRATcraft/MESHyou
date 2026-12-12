Add-Type -AssemblyName System.Drawing

$root = Split-Path -Parent $PSScriptRoot
$iconPath = Join-Path $root "plugin\assets\icon.png"
$shotsDir = Join-Path $root "catalog\screenshots\ru.ratcraft.exam-countdown"

New-Item -ItemType Directory -Force -Path (Split-Path $iconPath) | Out-Null
New-Item -ItemType Directory -Force -Path $shotsDir | Out-Null

function New-Color([string]$hex) {
    return [System.Drawing.ColorTranslator]::FromHtml($hex)
}

function New-Brush([string]$hex) {
    return New-Object -TypeName System.Drawing.SolidBrush -ArgumentList (New-Color $hex)
}

function New-Font([float]$size, [bool]$bold) {
    $style = if ($bold) { [System.Drawing.FontStyle]::Bold } else { [System.Drawing.FontStyle]::Regular }
    return New-Object -TypeName System.Drawing.Font -ArgumentList @("Segoe UI", $size, $style, [System.Drawing.GraphicsUnit]::Pixel)
}

function New-RoundedPath([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    return $path
}

function Draw-Text($g, [string]$text, $font, $brush, [float]$x, [float]$y) {
    [void]$g.DrawString($text, $font, $brush, $x, $y)
}

function Draw-Centered($g, [string]$text, $font, $brush, [float]$x, [float]$y, [float]$w, [float]$h) {
    $sf = New-Object System.Drawing.StringFormat
    $sf.Alignment = [System.Drawing.StringAlignment]::Center
    $sf.LineAlignment = [System.Drawing.StringAlignment]::Center
    $rect = New-Object System.Drawing.RectangleF($x, $y, $w, $h)
    [void]$g.DrawString($text, $font, $brush, $rect, $sf)
}

function Draw-Mockup([bool]$dark, [string]$outPath) {
    if ($dark) {
        $bg1 = "#141218"; $bg2 = "#1E1A24"
        $surface = "#211F26"; $surface2 = "#2B2831"
        $text = "#E6E0E9"; $secondary = "#CAC4D0"
        $primary = "#D0BCFF"; $container = "#4F378B"; $onContainer = "#EADDFF"
        $outline = "#49454F"; $shadow = "#66000000"
    } else {
        $bg1 = "#F7F2FA"; $bg2 = "#EEE6F6"
        $surface = "#FFFFFF"; $surface2 = "#F3EDF7"
        $text = "#1D1B20"; $secondary = "#49454F"
        $primary = "#6750A4"; $container = "#EADDFF"; $onContainer = "#21005D"
        $outline = "#CAC4D0"; $shadow = "#24000000"
    }

    $bmp = New-Object -TypeName System.Drawing.Bitmap -ArgumentList @(1080, 1920)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality

    $rect = New-Object System.Drawing.Rectangle(0, 0, 1080, 1920)
    $gradient = New-Object -TypeName System.Drawing.Drawing2D.LinearGradientBrush -ArgumentList @(
        $rect, (New-Color $bg1), (New-Color $bg2),
        [System.Drawing.Drawing2D.LinearGradientMode]::Vertical
    )
    $g.FillRectangle($gradient, $rect)

    Draw-Text $g "14:13" (New-Font 24 $true) (New-Brush $text) 64 24
    $signalPen = New-Object -TypeName System.Drawing.Pen -ArgumentList @((New-Color $text), 5)
    foreach ($i in 0..3) {
        $h = 8 + ($i * 6)
        $g.DrawLine($signalPen, 900 + ($i * 14), 46 - $h, 900 + ($i * 14), 46)
    }
    $g.DrawRectangle((New-Object -TypeName System.Drawing.Pen -ArgumentList @((New-Color $text), 3)), 962, 26, 46, 22)
    $g.FillRectangle((New-Brush $text), 968, 32, 30, 10)

    Draw-Text $g "Добрый день," (New-Font 30 $false) (New-Brush $secondary) 64 120
    Draw-Text $g "Иван" (New-Font 48 $true) (New-Brush $text) 64 162
    Draw-Text $g "12 декабря, суббота" (New-Font 22 $false) (New-Brush $secondary) 64 230

    $cardShadow = New-RoundedPath 70 306 952 520 40
    $g.FillPath((New-Brush $shadow), $cardShadow)
    $card = New-RoundedPath 64 300 952 520 40
    $g.FillPath((New-Brush $surface), $card)

    Draw-Text $g "ДО ЭКЗАМЕНА" (New-Font 18 $true) (New-Brush $primary) 112 348
    Draw-Text $g "Алгебра" (New-Font 48 $true) (New-Brush $text) 112 392
    Draw-Text $g "3 дня" (New-Font 36 $true) (New-Brush $primary) 112 474
    Draw-Text $g "20.12 · 10:00" (New-Font 24 $false) (New-Brush $secondary) 112 544
    Draw-Text $g "Каб. 312" (New-Font 24 $false) (New-Brush $secondary) 112 586

    $calendarPen = New-Object -TypeName System.Drawing.Pen -ArgumentList @((New-Color $primary), 6)
    $calendarPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $calendarPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $calendar = New-RoundedPath 820 358 120 108 16
    $g.DrawPath($calendarPen, $calendar)
    $g.DrawLine($calendarPen, 820, 398, 940, 398)
    $g.DrawLine($calendarPen, 852, 338, 852, 372)
    $g.DrawLine($calendarPen, 908, 338, 908, 372)
    $g.FillEllipse((New-Brush $primary), 872, 428, 16, 16)

    $button = New-RoundedPath 112 664 430 92 46
    $g.FillPath((New-Brush $container), $button)
    Draw-Centered $g "Открыть экзамены" (New-Font 24 $true) (New-Brush $onContainer) 132 664 390 92

    $card2Shadow = New-RoundedPath 70 876 952 170 36
    $g.FillPath((New-Brush $shadow), $card2Shadow)
    $card2 = New-RoundedPath 64 870 952 170 36
    $g.FillPath((New-Brush $surface2), $card2)
    Draw-Text $g "Сегодня" (New-Font 28 $true) (New-Brush $text) 112 908
    Draw-Text $g "5 уроков · 2 домашних задания" (New-Font 22 $false) (New-Brush $secondary) 112 956
    $chevronPen = New-Object -TypeName System.Drawing.Pen -ArgumentList @((New-Color $secondary), 5)
    $chevronPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $chevronPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $g.DrawLines($chevronPen, @(
        (New-Object System.Drawing.PointF(944, 936)),
        (New-Object System.Drawing.PointF(964, 956)),
        (New-Object System.Drawing.PointF(944, 976))
    ))

    $navShadow = New-RoundedPath 70 1736 952 126 63
    $g.FillPath((New-Brush $shadow), $navShadow)
    $nav = New-RoundedPath 64 1730 952 126 63
    $g.FillPath((New-Brush $surface), $nav)

    $active = New-RoundedPath 88 1750 210 86 43
    $g.FillPath((New-Brush $container), $active)
    Draw-Centered $g "Главная" (New-Font 18 $true) (New-Brush $onContainer) 88 1750 210 86
    Draw-Centered $g "Расписание" (New-Font 18 $false) (New-Brush $secondary) 314 1750 210 86
    Draw-Centered $g "ДЗ" (New-Font 18 $false) (New-Brush $secondary) 540 1750 210 86
    Draw-Centered $g "Оценки" (New-Font 18 $false) (New-Brush $secondary) 766 1750 210 86

    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
}

function Draw-Icon([string]$outPath) {
    $size = 512
    $bmp = New-Object -TypeName System.Drawing.Bitmap -ArgumentList @($size, $size)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
    $g.Clear([System.Drawing.Color]::Transparent)

    $rect = New-Object System.Drawing.Rectangle(0, 0, $size, $size)
    $gradient = New-Object -TypeName System.Drawing.Drawing2D.LinearGradientBrush -ArgumentList @(
        $rect, (New-Color "#7F67BE"), (New-Color "#4F378B"),
        [System.Drawing.Drawing2D.LinearGradientMode]::ForwardDiagonal
    )
    $bg = New-RoundedPath 0 0 512 512 112
    $g.FillPath($gradient, $bg)

    $whitePen = New-Object -TypeName System.Drawing.Pen -ArgumentList @([System.Drawing.Color]::White, 18)
    $whitePen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $whitePen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $calendar = New-RoundedPath 112 136 288 256 40
    $g.DrawPath($whitePen, $calendar)
    $g.DrawLine($whitePen, 112, 208, 400, 208)
    $g.DrawLine($whitePen, 176, 96, 176, 160)
    $g.DrawLine($whitePen, 336, 96, 336, 160)

    $star = New-Object 'System.Drawing.PointF[]' 10
    $cx = 256.0; $cy = 318.0; $outer = 64.0; $inner = 26.0
    for ($i = 0; $i -lt 10; $i++) {
        $angle = (-90 + ($i * 36)) * [Math]::PI / 180
        $radius = if ($i % 2 -eq 0) { $outer } else { $inner }
        $star[$i] = New-Object System.Drawing.PointF(
            [float]($cx + $radius * [Math]::Cos($angle)),
            [float]($cy + $radius * [Math]::Sin($angle))
        )
    }
    $g.FillPolygon([System.Drawing.Brushes]::White, $star)

    $small = New-Object -TypeName System.Drawing.Bitmap -ArgumentList @(128, 128)
    $g2 = [System.Drawing.Graphics]::FromImage($small)
    $g2.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g2.DrawImage($bmp, 0, 0, 128, 128)
    $small.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)

    $g2.Dispose(); $small.Dispose(); $g.Dispose(); $bmp.Dispose()
}

Draw-Icon $iconPath
Draw-Mockup $false (Join-Path $shotsDir "light.png")
Draw-Mockup $true (Join-Path $shotsDir "dark.png")

Write-Output "icon: $iconPath"
Write-Output "light: $(Join-Path $shotsDir 'light.png')"
Write-Output "dark: $(Join-Path $shotsDir 'dark.png')"
