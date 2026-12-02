import React, { useState, useEffect } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import MovieCard from '../components/MovieCard'
import { SkeletonCard, ErrorMessage } from '../components/LoadingAndError'
import { movieService } from '../services/apiService'
import { Film } from 'lucide-react'

// Helper function to safely get a movie ID
const getMovieId = (movie, index) => {
  if (movie?.id && movie.id !== 'undefined' && movie.id !== 'null') {
    return movie.id
  }
  console.warn('Movie missing database ID:', movie?.title)
  return null
}
function HomePage() {
  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [selectedCategory, setSelectedCategory] = useState('All')
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()

  const categories = ['All', 'Action', 'Drama', 'Sci-Fi', 'Comedy', 'Thriller', 'Adventure']

  useEffect(() => {
    fetchMovies()
  }, [])

  const fetchMovies = async () => {
    try {
      setLoading(true)
      setError(null)
      const data = await movieService.getAll()
      console.log('Fetched movies:', data) // Debug log
      setMovies(data || [])
    } catch (err) {
      console.error('Movies fetch error:', err) // Debug log
      setError('Failed to load movies. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const searchQuery = searchParams.get('search')?.toLowerCase() || ''

  const filteredMovies = movies
    .filter(movie => {
      if (!movie.id || movie.id === 'undefined' || movie.id === 'null') {
        console.warn('Skipping movie without valid ID:', movie)
        return false
      }
      
      const matchesSearch = movie.title?.toLowerCase().includes(searchQuery)
      const genre = movie.genre?.toLowerCase() || ''
      const matchesCategory = selectedCategory === 'All' ||
        (selectedCategory === 'Sci-Fi'
          ? /sci[\s-]?fi|science fiction/.test(genre)
          : genre.includes(selectedCategory.toLowerCase()))

      return matchesSearch && matchesCategory
    })

  const handleBook = (id) => {
    if (!id || id === 'undefined' || id === 'null') {
      console.error('Invalid movie ID:', id)
      return
    }
    navigate(`/movies/${id}`)
  }

  if (error) {
    return (
      <div className="app-container page min-h-[70vh] flex items-center justify-center">
        <ErrorMessage message={error} onRetry={fetchMovies} />
      </div>
    )
  }

  return (
    <div className="app-container page py-12 sm:py-16">
      {/* Header and Title */}
      <div className="text-center mb-10 max-w-2xl mx-auto">
        <p className="mb-3 inline-flex items-center gap-2 rounded-full border border-pink-500/20 bg-pink-500/10 px-4 py-1.5 text-[10px] font-extrabold uppercase tracking-[0.2em] text-pink-600 dark:text-pink-300">
          <Film className="h-3.5 w-3.5" />
          Your next favorite starts here
        </p>
        <h1 className="text-4xl sm:text-5xl font-black text-slate-950 dark:text-white tracking-tight uppercase mb-3">
          Choose Movie
        </h1>
        <p className="text-sm font-semibold text-slate-600 dark:text-slate-400 tracking-wider">
          Find the best cinematic experiences showing today
        </p>
      </div>

      {/* Categories Horizontal Bar */}
      <div className="flex items-center gap-3 overflow-x-auto pb-4 mb-10 justify-start sm:justify-center scrollbar-none">
        {categories.map((category) => (
          <button
            key={category}
            onClick={() => setSelectedCategory(category)}
            className={`px-6 py-2.5 rounded-full text-xs font-bold uppercase tracking-wider transition-all duration-300 border ${
              selectedCategory === category
                ? 'bg-gradient-to-r from-pink-500 to-violet-600 text-white border-transparent shadow-lg shadow-pink-500/20 scale-105'
                : 'bg-slate-100 text-slate-600 border-slate-200 hover:bg-slate-200 hover:text-slate-950 dark:bg-white/5 dark:text-slate-400 dark:border-white/10 dark:hover:bg-white/10 dark:hover:text-white'
            }`}
            aria-pressed={selectedCategory === category}
          >
            {category}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6">
          {Array.from({ length: 10 }).map((_, i) => (
            <SkeletonCard key={i} />
          ))}
        </div>
      ) : filteredMovies.length > 0 ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6">
          {filteredMovies.map((movie, index) => {
            const movieId = getMovieId(movie)
            return (
              <MovieCard 
                key={movieId || index} 
                movie={movie} 
                movieId={movieId}
                onBook={handleBook} 
              />
            )
          })}
        </div>
      ) : (
        <div className="mx-auto max-w-2xl rounded-3xl border border-slate-200 bg-white px-6 py-16 text-center shadow-sm dark:border-white/10 dark:bg-white/5 dark:backdrop-blur-md">
          <div className="mx-auto mb-5 flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500 dark:bg-white/10 dark:text-slate-300">
            <Film className="h-7 w-7" />
          </div>
          <h2 className="text-xl font-extrabold text-slate-900 dark:text-white">
            {movies.length === 0
              ? 'No movies are available yet'
              : searchQuery
                ? 'No movies match your search'
                : `No ${selectedCategory} movies found`}
          </h2>
          <p className="mt-2 text-sm leading-6 text-slate-600 dark:text-slate-400">
            {movies.length === 0
              ? 'Movies will appear here as soon as they are added to the catalogue.'
              : 'Try a different search or category to find a movie.'}
          </p>
          {(searchQuery || selectedCategory !== 'All') && (
            <button
              type="button"
              onClick={() => {
                setSelectedCategory('All')
                navigate('/', { replace: true })
              }}
              className="btn-secondary mt-6"
            >
              Clear filters
            </button>
          )}
        </div>
      )}
    </div>
  )
}

export default HomePage