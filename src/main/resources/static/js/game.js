 

const API_BASE = '/api/game';
const PLAYER_COLORS = ['#ef4444', '#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6'];
const DICE_FACES = ['⚀', '⚁', '⚂', '⚃', '⚄', '⚅'];

 
const COLORS = {
    cellEven: '#f5f3ff',     
    cellOdd: '#ede9fe',      
    wood: '#8B4513',         
    snakeBody: '#2E7D32',    
    snakeHighlight: '#81C784',  
    snakeHead: '#1B5E20',    
    snakeEye: '#FFFF00',     
    cellNumber: '#7c3aed'    
};

class SnakeLadderGame {
    constructor() {
        this.canvas = document.getElementById('game-canvas');
        this.ctx = this.canvas.getContext('2d');
        this.gameId = null;
        this.gameState = null;
        this.tileSize = 55;
        this.animating = false;
        this.autoPlaying = false;
        this.speedMultiplier = 1;

        this.initEventListeners();
        this.updateSliderLabels();

         
        document.getElementById('dice1').dataset.value = '6';
        document.getElementById('dice2').dataset.value = '6';
    }

    initEventListeners() {
        document.getElementById('player-count').addEventListener('input', () => this.updateSliderLabels());
        document.getElementById('board-size').addEventListener('input', () => this.updateSliderLabels());
        document.getElementById('speed-slider').addEventListener('input', (e) => {
            this.speedMultiplier = parseFloat(e.target.value);
        });

        document.getElementById('start-game-btn').addEventListener('click', () => this.startGame());
        document.getElementById('roll-dice-btn').addEventListener('click', () => this.rollDice());
        document.getElementById('auto-play-btn').addEventListener('click', () => this.toggleAutoPlay());
        document.getElementById('new-game-btn').addEventListener('click', () => this.showSetup());
        document.getElementById('two-dice').addEventListener('change', () => this.updateDiceVisibility());
        window.addEventListener('resize', () => this.updateCanvasSize() && this.render());
    }

    updateSliderLabels() {
        const playerCount = document.getElementById('player-count').value;
        const boardSize = document.getElementById('board-size').value;
        document.getElementById('player-count-label').textContent = playerCount;
        document.getElementById('board-size-label').textContent = `${boardSize}x${boardSize}`;
    }

    updateDiceVisibility() {
        const twoDice = document.getElementById('two-dice').checked;
        document.getElementById('dice2').classList.toggle('hidden', !twoDice);
    }

    updateCanvasSize() {
        if (!this.gameState) return false;

        let maxCanvasSize;
         
        if (window.innerWidth <= 1000) {
            maxCanvasSize = window.innerWidth - 40;  
        } else {
            maxCanvasSize = Math.min(window.innerWidth - 450, 650);
        }

        this.tileSize = Math.floor(maxCanvasSize / this.gameState.cols);
        this.canvas.width = this.tileSize * this.gameState.cols;
        this.canvas.height = this.tileSize * this.gameState.rows;
        return true;
    }

    showSetup() {
        document.getElementById('setup-panel').classList.remove('hidden');
        document.getElementById('game-panel').classList.add('hidden');
        document.getElementById('roll-dice-btn').disabled = true;
        document.getElementById('auto-play-btn').disabled = true;
        document.getElementById('auto-play-btn').textContent = '▶ Auto Play';
        this.autoPlaying = false;
        this.setStatus('Configure your game and press Start!');
        document.getElementById('leaderboard').innerHTML = '';

         
        document.getElementById('controls-panel').classList.add('hidden');
        document.getElementById('dice-panel').classList.add('hidden');
        document.getElementById('status-panel').classList.add('hidden');
        document.getElementById('leaderboard-panel').classList.add('hidden');

         
        document.getElementById('dice1').dataset.value = '6';
        document.getElementById('dice2').dataset.value = '6';

         
        this.gameId = null;
        this.gameState = null;
    }


    async startGame() {
        const playerCount = parseInt(document.getElementById('player-count').value);
        const boardSize = parseInt(document.getElementById('board-size').value);
        const useTwoDice = document.getElementById('two-dice').checked;

        try {
            const response = await fetch(`${API_BASE}/new`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ playerCount, boardSize, useTwoDice })
            });

            this.gameState = await response.json();
            this.gameId = this.gameState.gameId;

            this.gameId = this.gameState.gameId;

            this.updateCanvasSize();

            document.getElementById('setup-panel').classList.add('hidden');
            document.getElementById('game-panel').classList.remove('hidden');
            document.getElementById('roll-dice-btn').disabled = false;
            document.getElementById('auto-play-btn').disabled = false;
            document.getElementById('dice2').classList.toggle('hidden', !useTwoDice);

             
            document.getElementById('controls-panel').classList.remove('hidden');
            document.getElementById('dice-panel').classList.remove('hidden');
            document.getElementById('status-panel').classList.remove('hidden');
            document.getElementById('leaderboard-panel').classList.remove('hidden');

            this.render();
            this.updateLeaderboard();
            this.setStatus(`🎲 ${this.gameState.players[0].name}'s turn - Roll the dice!`);

        } catch (error) {
            console.error('Failed to start game:', error);
            this.setStatus('❌ Error: Failed to start game');
        }
    }

    async rollDice() {
        if (this.animating || !this.gameId) return;

        try {
            this.animating = true;
            this.animating = true;
            this.setControlsDisabled(true);

            await this.animateDice();

            const response = await fetch(`${API_BASE}/${this.gameId}/roll`, { method: 'POST' });
            const result = await response.json();

            this.showDice(result.dice1, result.dice2);

            const stateResponse = await fetch(`${API_BASE}/${this.gameId}`);
            this.gameState = await stateResponse.json();

            if (result.path && result.path.length > 0) {
                await this.animatePieceMovement(result.playerIndex, result.path);
            }

            this.render();
            this.updateLeaderboard();
            this.setStatus(result.message);

            this.animating = false;

            if (result.gameOver) {
                this.setControlsDisabled(true);
                document.getElementById('auto-play-btn').disabled = true; // Ensure auto-play is also dead
                this.autoPlaying = false;
                this.setStatus('🏆 Game Over! ' + result.message);
            } else {
                // Check for bonus roll using backend flag
                if (result.bonusRoll) {
                    // Keep controls disabled for bonus turn
                    this.setStatus(result.message + ' (Auto-rolling...)');
                    // Delay to let user see the result before rolling again
                    setTimeout(() => this.rollDice(), 1000 / this.speedMultiplier);
                } else {
                    this.setControlsDisabled(false);
                    if (this.autoPlaying) {
                        setTimeout(() => this.rollDice(), 400 / this.speedMultiplier);
                    }
                }
            }

        } catch (error) {
            console.error('Failed to roll dice:', error);
            this.animating = false;
            this.setControlsDisabled(false);
        }
    }

    toggleAutoPlay() {
        this.autoPlaying = !this.autoPlaying;
        const btn = document.getElementById('auto-play-btn');

        if (this.autoPlaying) {
            btn.textContent = '⏸ Pause';
            if (!this.animating) this.rollDice();
        } else {
            btn.textContent = '▶ Auto Play';
        }
    }

    async animateDice() {
        const dice1 = document.getElementById('dice1');
        const dice2 = document.getElementById('dice2');
        const duration = 250 / this.speedMultiplier;
        const interval = 40;
        const iterations = Math.floor(duration / interval);

        dice1.classList.add('rolling');
        if (this.gameState.useTwoDice) dice2.classList.add('rolling');

        for (let i = 0; i < iterations; i++) {
            // Update data-value for CSS to show correct dots
            dice1.dataset.value = Math.floor(Math.random() * 6) + 1;
            if (this.gameState.useTwoDice) {
                dice2.dataset.value = Math.floor(Math.random() * 6) + 1;
            }
            await this.sleep(interval);
        }

        dice1.classList.remove('rolling');
        dice2.classList.remove('rolling');
    }

    showDice(value1, value2) {
        // Update data-value attribute - CSS handles the dot display
        document.getElementById('dice1').dataset.value = value1;
        if (value2 > 0) {
            document.getElementById('dice2').dataset.value = value2;
        }
    }

    async animatePieceMovement(playerIndex, path) {
        for (const position of path) {
            this.gameState.players[playerIndex].position = position;
            this.render();
            await this.sleep(120 / this.speedMultiplier);
        }
    }

    sleep(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    setStatus(text) {
        document.getElementById('status-text').textContent = text;
    }

    updateLeaderboard() {
        const container = document.getElementById('leaderboard');
        container.innerHTML = '';

        this.gameState.players.forEach((player, index) => {
            const row = document.createElement('div');
            row.className = 'player-row';
            if (index === this.gameState.currentPlayerIndex && !this.gameState.gameOver) {
                row.classList.add('active');
            }

            const dot = document.createElement('div');
            dot.className = `player-dot player-color-${index}`;

            const name = document.createElement('span');
            name.className = 'player-name';
            let nameText = player.name;
            if (player.rank >= 0 && player.rank < 3) {
                nameText += ' ' + ['🥇', '🥈', '🥉'][player.rank];
            }
            name.textContent = nameText;

            // Turns count
            const turns = document.createElement('span');
            turns.className = 'player-turns';
            turns.textContent = `${player.turns || 0}`;
            turns.title = 'Number of turns taken';

            const pos = document.createElement('span');
            pos.className = 'player-position';
            pos.textContent = player.position;

            row.appendChild(dot);
            row.appendChild(name);
            row.appendChild(turns);
            row.appendChild(pos);
            container.appendChild(row);
        });
    }

    render() {
        if (!this.gameState) return;

        const { rows, cols, snakes, ladders, players } = this.gameState;

        this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
        this.drawBoard(rows, cols);

        // Draw ladders first (behind snakes) - exact JavaFX order
        ladders.forEach(ladder => this.drawRealisticLadder(ladder, rows, cols));

        // Draw snakes on top
        snakes.forEach(snake => this.drawRealisticSnake(snake, rows, cols));

        // Draw players on top
        players.forEach((player, index) => {
            if (player.position >= 1) {
                this.drawPlayer(player.position, index, rows, cols);
            }
        });
    }

    drawBoard(rows, cols) {
        for (let r = 0; r < rows; r++) {
            for (let c = 0; c < cols; c++) {
                const x = c * this.tileSize;
                const y = r * this.tileSize;

                // Exact JavaFX cell coloring
                const isEven = (r + c) % 2 === 0;
                this.ctx.fillStyle = isEven ? COLORS.cellEven : COLORS.cellOdd;
                this.ctx.fillRect(x, y, this.tileSize, this.tileSize);

                // Subtle border
                this.ctx.strokeStyle = '#ddd6fe';
                this.ctx.lineWidth = 0.5;
                this.ctx.strokeRect(x, y, this.tileSize, this.tileSize);

                // Cell number - exact JavaFX positioning
                const rowFromBottom = rows - 1 - r;
                const cellNumber = rowFromBottom % 2 === 0
                    ? rowFromBottom * cols + c + 1
                    : rowFromBottom * cols + (cols - c);

                this.ctx.fillStyle = COLORS.cellNumber;
                this.ctx.font = `bold ${Math.max(11, this.tileSize / 4)}px Arial`;
                this.ctx.textAlign = 'left';
                this.ctx.textBaseline = 'top';
                this.ctx.fillText(cellNumber, x + 6, y + 4);

                // START label (cell 1)
                if (cellNumber === 1) {
                    this.ctx.fillStyle = 'rgba(76, 175, 80, 0.2)';
                    const labelWidth = 40;
                    const labelHeight = 16;
                    const labelX = x + (this.tileSize - labelWidth) / 2;
                    const labelY = y + (this.tileSize - labelHeight) / 2;
                    this.roundRect(labelX, labelY, labelWidth, labelHeight, 3);
                    this.ctx.fill();

                    this.ctx.fillStyle = '#4CAF50';
                    this.ctx.font = 'bold 11px Arial';
                    this.ctx.textAlign = 'center';
                    this.ctx.textBaseline = 'middle';
                    this.ctx.fillText('START', x + this.tileSize / 2, y + this.tileSize / 2);
                }

                // END label (last cell)
                if (cellNumber === rows * cols) {
                    this.ctx.fillStyle = 'rgba(244, 67, 54, 0.2)';
                    const labelWidth = 30;
                    const labelHeight = 16;
                    const labelX = x + (this.tileSize - labelWidth) / 2;
                    const labelY = y + (this.tileSize - labelHeight) / 2;
                    this.roundRect(labelX, labelY, labelWidth, labelHeight, 3);
                    this.ctx.fill();

                    this.ctx.fillStyle = '#F44336';
                    this.ctx.font = 'bold 11px Arial';
                    this.ctx.textAlign = 'center';
                    this.ctx.textBaseline = 'middle';
                    this.ctx.fillText('END', x + this.tileSize / 2, y + this.tileSize / 2);
                }
            }
        }
    }

    roundRect(x, y, w, h, r) {
        this.ctx.beginPath();
        this.ctx.moveTo(x + r, y);
        this.ctx.lineTo(x + w - r, y);
        this.ctx.quadraticCurveTo(x + w, y, x + w, y + r);
        this.ctx.lineTo(x + w, y + h - r);
        this.ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
        this.ctx.lineTo(x + r, y + h);
        this.ctx.quadraticCurveTo(x, y + h, x, y + h - r);
        this.ctx.lineTo(x, y + r);
        this.ctx.quadraticCurveTo(x, y, x + r, y);
        this.ctx.closePath();
    }

    getCellCenter(position, rows, cols) {
        // Exact JavaFX getCellPosition logic
        const index = position - 1;
        const rowFromBottom = Math.floor(index / cols);
        const leftToRight = (rowFromBottom % 2 === 0);
        const row = rows - 1 - rowFromBottom;
        const colInRow = index % cols;
        const col = leftToRight ? colInRow : cols - 1 - colInRow;

        return {
            x: col * this.tileSize + this.tileSize / 2,
            y: row * this.tileSize + this.tileSize / 2
        };
    }

    // EXACT copy of JavaFX drawRealisticSnake
    drawRealisticSnake(snake, rows, cols) {
        const start = this.getCellCenter(snake.start, rows, cols);
        const end = this.getCellCenter(snake.end, rows, cols);

        const sx = start.x;
        const sy = start.y;
        const ex = end.x;
        const ey = end.y;

        // Exact JavaFX curve calculation
        const midX = (sx + ex) / 2;
        const midY = (sy + ey) / 2;
        const dx = ex - sx;
        const dy = ey - sy;
        const perpX = -dy * 0.4;
        const perpY = dx * 0.4;
        const c1x = midX + perpX;
        const c1y = midY + perpY;
        const c2x = midX - perpX * 0.5;
        const c2y = midY - perpY * 0.5;

        // Snake body shadow
        this.ctx.shadowColor = 'rgba(0, 0, 0, 0.4)';
        this.ctx.shadowBlur = 5;
        this.ctx.shadowOffsetX = 2;
        this.ctx.shadowOffsetY = 2;

        // Main body - exact JavaFX color #2E7D32
        this.ctx.beginPath();
        this.ctx.moveTo(sx, sy);
        this.ctx.bezierCurveTo(c1x, c1y, c2x, c2y, ex, ey);
        this.ctx.strokeStyle = COLORS.snakeBody;
        this.ctx.lineWidth = 12;
        this.ctx.lineCap = 'round';
        this.ctx.stroke();

        // Reset shadow
        this.ctx.shadowColor = 'transparent';
        this.ctx.shadowBlur = 0;
        this.ctx.shadowOffsetX = 0;
        this.ctx.shadowOffsetY = 0;

        // Highlight line - exact JavaFX color #81C784
        this.ctx.beginPath();
        this.ctx.moveTo(sx, sy);
        this.ctx.bezierCurveTo(c1x, c1y, c2x, c2y, ex, ey);
        this.ctx.strokeStyle = COLORS.snakeHighlight;
        this.ctx.lineWidth = 4;
        this.ctx.stroke();

        // Snake head - exact JavaFX
        const headRadius = 10;
        this.ctx.beginPath();
        this.ctx.arc(sx, sy, headRadius, 0, Math.PI * 2);
        this.ctx.fillStyle = COLORS.snakeHead;
        this.ctx.fill();
        this.ctx.strokeStyle = '#43A047';
        this.ctx.lineWidth = 1;
        this.ctx.stroke();

        // Eyes - exact JavaFX: yellow with black pupils
        const eyeOffset = 4;

        // Eye 1
        this.ctx.beginPath();
        this.ctx.arc(sx + 5, sy - eyeOffset, 2, 0, Math.PI * 2);
        this.ctx.fillStyle = COLORS.snakeEye;
        this.ctx.fill();

        // Eye 2
        this.ctx.beginPath();
        this.ctx.arc(sx + 5, sy + eyeOffset, 2, 0, Math.PI * 2);
        this.ctx.fillStyle = COLORS.snakeEye;
        this.ctx.fill();

        // Pupil 1
        this.ctx.beginPath();
        this.ctx.arc(sx + 5, sy - eyeOffset, 0.8, 0, Math.PI * 2);
        this.ctx.fillStyle = 'black';
        this.ctx.fill();

        // Pupil 2
        this.ctx.beginPath();
        this.ctx.arc(sx + 5, sy + eyeOffset, 0.8, 0, Math.PI * 2);
        this.ctx.fillStyle = 'black';
        this.ctx.fill();
    }

    // EXACT copy of JavaFX drawRealisticLadder
    drawRealisticLadder(ladder, rows, cols) {
        const start = this.getCellCenter(ladder.start, rows, cols);
        const end = this.getCellCenter(ladder.end, rows, cols);

        const sx = start.x;
        const sy = start.y;
        const ex = end.x;
        const ey = end.y;

        // Rail offset = 10 in JavaFX
        const railOffset = 10;

        // Shadow for rails
        this.ctx.shadowColor = 'rgba(0, 0, 0, 0.3)';
        this.ctx.shadowBlur = 5;
        this.ctx.shadowOffsetX = 2;
        this.ctx.shadowOffsetY = 2;

        // Left rail - exact JavaFX
        this.ctx.beginPath();
        this.ctx.moveTo(sx - railOffset, sy);
        this.ctx.lineTo(ex - railOffset, ey);
        this.ctx.strokeStyle = COLORS.wood;
        this.ctx.lineWidth = 5;
        this.ctx.lineCap = 'round';
        this.ctx.stroke();

        // Right rail
        this.ctx.beginPath();
        this.ctx.moveTo(sx + railOffset, sy);
        this.ctx.lineTo(ex + railOffset, ey);
        this.ctx.stroke();

        // Reset shadow
        this.ctx.shadowColor = 'transparent';
        this.ctx.shadowBlur = 0;

        // Calculate rungs - exact JavaFX formula
        const distance = Math.sqrt(Math.pow(ex - sx, 2) + Math.pow(ey - sy, 2));
        let rungs = Math.floor(distance / 20);
        if (rungs < 3) rungs = 3;

        const dx = (ex - sx) / rungs;
        const dy = (ey - sy) / rungs;

        // Draw rungs (i = 1 to rungs-1, not 0 to rungs) - exact JavaFX
        this.ctx.strokeStyle = this.darkenColor(COLORS.wood);
        this.ctx.lineWidth = 3;

        for (let i = 1; i < rungs; i++) {
            this.ctx.beginPath();
            this.ctx.moveTo(sx - railOffset + dx * i, sy + dy * i);
            this.ctx.lineTo(sx + railOffset + dx * i, sy + dy * i);
            this.ctx.stroke();
        }
    }

    darkenColor(hex) {
        // Darken the wood color for rungs
        const r = parseInt(hex.slice(1, 3), 16) * 0.7;
        const g = parseInt(hex.slice(3, 5), 16) * 0.7;
        const b = parseInt(hex.slice(5, 7), 16) * 0.7;
        return `rgb(${Math.floor(r)}, ${Math.floor(g)}, ${Math.floor(b)})`;
    }

    drawPlayer(position, playerIndex, rows, cols) {
        const center = this.getCellCenter(position, rows, cols);
        const radius = this.tileSize / 3.5;

        // Offset for stacking
        const offset = this.tileSize / 5;
        const offsets = [
            { x: -offset, y: -offset },
            { x: offset, y: -offset },
            { x: -offset, y: offset },
            { x: offset, y: offset },
            { x: 0, y: -offset },
            { x: 0, y: offset }
        ];

        const off = offsets[playerIndex % 6];
        const x = center.x + off.x;
        const y = center.y + off.y;

        const color = PLAYER_COLORS[playerIndex];

        // Player circle with gradient (like JavaFX)
        const gradient = this.ctx.createRadialGradient(x - 2, y - 2, 0, x, y, radius);
        gradient.addColorStop(0, this.lightenColor(color, 40));
        gradient.addColorStop(1, color);

        this.ctx.beginPath();
        this.ctx.arc(x, y, radius, 0, Math.PI * 2);
        this.ctx.fillStyle = gradient;
        this.ctx.fill();

        // White border
        this.ctx.strokeStyle = 'white';
        this.ctx.lineWidth = 2;
        this.ctx.stroke();

        // Player initial
        this.ctx.fillStyle = 'white';
        this.ctx.font = `bold ${radius}px Arial`;
        this.ctx.textAlign = 'center';
        this.ctx.textBaseline = 'middle';
        this.ctx.fillText(this.gameState.players[playerIndex].name[0], x, y + 1);
    }

    lightenColor(color, percent) {
        const num = parseInt(color.replace('#', ''), 16);
        const amt = Math.round(2.55 * percent);
        const R = Math.min(255, (num >> 16) + amt);
        const G = Math.min(255, ((num >> 8) & 0x00FF) + amt);
        const B = Math.min(255, (num & 0x0000FF) + amt);
        return `rgb(${R}, ${G}, ${B})`;
    }

    setControlsDisabled(disabled) {
        document.getElementById('roll-dice-btn').disabled = disabled;
        
        // If disabling, we might want to disable auto-play toggle too, 
        // OR just leave it to allow pausing.
        // User request specifically mentioned "roll dice button must be disabled".
        // But for safety during critical animation, maybe disable new-game too?
        document.getElementById('new-game-btn').disabled = disabled;
        document.getElementById('two-dice').disabled = disabled;
    }
}

document.addEventListener('DOMContentLoaded', () => {
    window.game = new SnakeLadderGame();
});
